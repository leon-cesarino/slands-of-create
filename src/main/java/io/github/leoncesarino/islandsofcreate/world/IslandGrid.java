package io.github.leoncesarino.islandsofcreate.world;

import io.github.leoncesarino.islandsofcreate.config.IslandSettings;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Distribuição determinística de ilhas. Java puro, thread-safe.
 *
 * <h2>Como funciona</h2>
 *
 * O mundo é dividido em células quadradas de lado {@code S}. Cada célula tem um
 * <i>candidato</i>: uma ilha em posição aleatória dentro da célula, com raio e
 * prioridade vindos do hash da seed. Um candidato é <i>aceito</i> (vira ilha) só se
 * nenhum candidato em conflito com ele tiver prioridade maior. Dois candidatos estão
 * em conflito quando ficariam a menos de {@code minGap + SAFETY_MARGIN + raio1 + raio2}
 * blocos de borda a borda.
 *
 * <p>Garantia: duas ilhas aceitas nunca estão em conflito. Se estivessem, a de
 * menor prioridade seria recusada pela de maior prioridade. Então a distância
 * mínima entre bordas é sempre {@code minGap + SAFETY_MARGIN} ou mais.
 *
 * <p>Não há garantia de distância máxima: a distribuição é irregular, e pode haver
 * vazios maiores que {@code maxGap}. A densidade média vem de {@code maxGap}.
 *
 * <p>A ilha inicial está sempre em (0, 0), sem conflito, e tem prioridade máxima:
 * candidatos em conflito com ela são recusados.
 */
public final class IslandGrid {
    private static final int CACHE_LIMIT = 8192;
    /** Menor lado de célula, para não criar células pequenas demais. */
    private static final int MIN_CELL = 256;

    private static final int SALT_CELL_X = 1;
    private static final int SALT_CELL_Z = 2;
    private static final int SALT_RADIUS = 3;
    private static final int SALT_THICKNESS = 4;
    private static final int SALT_LAYER = 5;
    private static final int SALT_VARIATION = 6;
    private static final int SALT_VILLAGE = 7;
    private static final int SALT_SHAPE = 8;
    private static final int SALT_PRIORITY = 9;

    private final IslandSettings settings;
    private final long seed;
    private final int[] layers;
    /** Lado de cada célula, em blocos. */
    private final int cell;
    /** Quantas células, em cada direção, podem conter um candidato em conflito. */
    private final int window;
    /** Distância máxima de um centro até uma ilha que a intersecta. */
    private final int maxReach;

    private final ConcurrentHashMap<Long, Island> candidates = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, Boolean> accepted = new ConcurrentHashMap<>();

    public IslandGrid(long worldSeed, IslandSettings settings) {
        this.settings = settings;
        this.seed = mix(mix(worldSeed) + settings.seedOffset);
        this.layers = new int[]{settings.layerLow, settings.layerMid, settings.layerHigh};
        this.cell = Math.max(MIN_CELL, settings.maxGap / 2);
        int maxSpawnOrRadius = Math.max(settings.maxRadius, settings.spawnRadius);
        int conflictMax = settings.minGap + IslandSettings.SAFETY_MARGIN + settings.maxRadius + maxSpawnOrRadius;
        this.window = (conflictMax + cell - 1) / cell + 1;
        this.maxReach = maxSpawnOrRadius;
    }

    public IslandSettings settings() {
        return settings;
    }

    /** Lado de cada célula da grade, em blocos. */
    public int cellSize() {
        return cell;
    }

    /**
     * A ilha da célula (cx, cz), ou {@code null} se o candidato foi recusado por
     * conflito. A ilha inicial está na célula (0, 0) e nunca é recusada.
     */
    public Island islandInCell(int cx, int cz) {
        return isAccepted(cx, cz) ? candidate(cx, cz) : null;
    }

    /**
     * Todas as ilhas aceitas cujo círculo máximo intersecta o retângulo
     * [minX..maxX] x [minZ..maxZ] (inclusivo).
     */
    public List<Island> islandsNear(int minX, int minZ, int maxX, int maxZ) {
        int firstX = Math.floorDiv(minX - maxReach, cell);
        int lastX = Math.floorDiv(maxX + maxReach, cell);
        int firstZ = Math.floorDiv(minZ - maxReach, cell);
        int lastZ = Math.floorDiv(maxZ + maxReach, cell);

        List<Island> result = new ArrayList<>(4);
        for (int cx = firstX; cx <= lastX; cx++) {
            for (int cz = firstZ; cz <= lastZ; cz++) {
                Island island = islandInCell(cx, cz);
                if (island != null && island.intersectsBox(minX, minZ, maxX, maxZ)) {
                    result.add(island);
                }
            }
        }
        return result;
    }

    /** A ilha cujo contorno contém a coluna (x, z), ou {@code null} se for vazio. */
    public Island islandAt(int x, int z) {
        for (Island island : islandsNear(x, z, x, z)) {
            if (island.contains(x, z)) {
                return island;
            }
        }
        return null;
    }

    private boolean isAccepted(int cx, int cz) {
        if (cx == 0 && cz == 0) {
            return true;
        }
        long key = key(cx, cz);
        Boolean cached = accepted.get(key);
        if (cached != null) {
            return cached;
        }
        boolean result = computeAccepted(cx, cz);
        if (accepted.size() >= CACHE_LIMIT) {
            accepted.clear();
        }
        accepted.put(key, result);
        return result;
    }

    private boolean computeAccepted(int cx, int cz) {
        Island me = candidate(cx, cz);
        long myPriority = priority(cx, cz);
        for (int ox = cx - window; ox <= cx + window; ox++) {
            for (int oz = cz - window; oz <= cz + window; oz++) {
                if (ox == cx && oz == cz) {
                    continue;
                }
                Island other = candidate(ox, oz);
                double conflict = settings.minGap + IslandSettings.SAFETY_MARGIN
                        + me.radius() + other.radius();
                double distance = Math.sqrt((double) me.distanceSqTo(other.centerX(), other.centerZ()));
                if (distance >= conflict) {
                    continue;
                }
                if (other.spawn() || beats(ox, oz, priority(ox, oz), cx, cz, myPriority)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Se o candidato (ax, az) tem prioridade maior que (bx, bz). Empate: a célula de índice maior. */
    private static boolean beats(int ax, int az, long aPriority, int bx, int bz, long bPriority) {
        if (aPriority != bPriority) {
            return aPriority > bPriority;
        }
        if (ax != bx) {
            return ax > bx;
        }
        return az > bz;
    }

    /** O candidato da célula, sempre o mesmo para a mesma seed. */
    private Island candidate(int cx, int cz) {
        long key = key(cx, cz);
        Island cached = candidates.get(key);
        if (cached != null) {
            return cached;
        }
        Island island = createCandidate(cx, cz);
        if (candidates.size() >= CACHE_LIMIT) {
            candidates.clear();
        }
        candidates.put(key, island);
        return island;
    }

    private Island createCandidate(int cx, int cz) {
        if (cx == 0 && cz == 0) {
            int top = IslandSettings.SPAWN_TOP_Y;
            int thickness = IslandSettings.SPAWN_THICKNESS;
            return new Island(0, 0, 0, 0, settings.spawnRadius, thickness,
                    top, top - thickness, Island.SPAWN_LAYER, true, false,
                    hash(cx, cz, SALT_SHAPE));
        }

        int centerX = (int) Math.floor(cx * (double) cell + unit(hash(cx, cz, SALT_CELL_X)) * cell);
        int centerZ = (int) Math.floor(cz * (double) cell + unit(hash(cx, cz, SALT_CELL_Z)) * cell);

        int radius = settings.minRadius
                + bounded(hash(cx, cz, SALT_RADIUS), settings.maxRadius - settings.minRadius + 1);
        int thickness = settings.minThickness
                + bounded(hash(cx, cz, SALT_THICKNESS), settings.maxThickness - settings.minThickness + 1);

        int layer = bounded(hash(cx, cz, SALT_LAYER), layers.length);
        int variation = bounded(hash(cx, cz, SALT_VARIATION), 2 * settings.layerVariation + 1)
                - settings.layerVariation;
        // A altura da camada é o meio vertical da ilha.
        int centerY = layers[layer] + variation;
        int top = centerY + thickness / 2;
        int bottom = top - thickness;

        boolean village = radius >= IslandSettings.VILLAGE_MIN_RADIUS
                && unit(hash(cx, cz, SALT_VILLAGE)) < settings.villageFrequency;

        return new Island(cx, cz, centerX, centerZ, radius, thickness, top, bottom,
                layer, false, village, hash(cx, cz, SALT_SHAPE));
    }

    private long priority(int cx, int cz) {
        return hash(cx, cz, SALT_PRIORITY);
    }

    private static long key(int cx, int cz) {
        return ((long) cx << 32) ^ (cz & 0xFFFFFFFFL);
    }

    private long hash(int cx, int cz, int salt) {
        long h = mix(seed ^ (cx * 0x9E3779B97F4A7C15L));
        h = mix(h ^ (cz * 0xC2B2AE3D27D4EB4FL));
        return mix(h + salt * 0x165667B19E3779F9L);
    }

    /** Inteiro uniforme em [0, bound). */
    private static int bounded(long hash, int bound) {
        return (int) ((hash >>> 33) % bound);
    }

    /** Número uniforme em [0, 1). */
    private static double unit(long hash) {
        return (hash >>> 11) * 0x1.0p-53;
    }

    /** Finalizador do SplitMix64. */
    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
