package io.github.leoncesarino.islandsofcreate.world;

import io.github.leoncesarino.islandsofcreate.config.IslandSettings;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Grade determinística de ilhas. Java puro, thread-safe.
 *
 * <p>O mundo é dividido em células quadradas de lado {@link IslandSettings#cellSize}.
 * A célula (i, j) é centrada em (i * cellSize, j * cellSize). Cada célula tem
 * exatamente uma ilha, com o centro deslocado de até {@code jitterHalfRange} em
 * cada eixo. A célula (0, 0) é sempre a ilha inicial, sem deslocamento.
 *
 * <p>Tudo sai de uma função hash de (seed do mundo + seed offset, célula, sal), sem
 * estado mutável: a mesma entrada dá sempre a mesma ilha, em qualquer ordem de
 * chamada e em qualquer thread. O cache interno só evita recalcular.
 *
 * <p>A prova de que o espaçamento respeita os limites está no Javadoc de
 * {@link IslandSettings}.
 */
public final class IslandGrid {
    private static final int CACHE_LIMIT = 2048;

    private static final int SALT_OFFSET_X = 1;
    private static final int SALT_OFFSET_Z = 2;
    private static final int SALT_RADIUS = 3;
    private static final int SALT_THICKNESS = 4;
    private static final int SALT_LAYER = 5;
    private static final int SALT_VARIATION = 6;
    private static final int SALT_VILLAGE = 7;
    private static final int SALT_SHAPE = 8;

    private final IslandSettings settings;
    private final long seed;
    private final int[] layers;
    /** Alcance máximo de uma ilha a partir do centro da sua célula: raio + jitter. */
    private final int reach;
    private final ConcurrentHashMap<Long, Island> cache = new ConcurrentHashMap<>();

    public IslandGrid(long worldSeed, IslandSettings settings) {
        this.settings = settings;
        this.seed = mix(mix(worldSeed) + settings.seedOffset);
        this.layers = new int[]{settings.layerLow, settings.layerMid, settings.layerHigh};
        this.reach = Math.max(settings.maxRadius, settings.spawnRadius) + settings.jitterHalfRange;
    }

    public IslandSettings settings() {
        return settings;
    }

    /** Índice da célula que contém a coordenada de bloco (vale para x e para z). */
    public int cellOf(int blockCoord) {
        return Math.floorDiv(blockCoord + settings.cellSize / 2, settings.cellSize);
    }

    /** A ilha da célula (cellX, cellZ). Toda célula tem uma. */
    public Island islandInCell(int cellX, int cellZ) {
        long key = ((long) cellX << 32) ^ (cellZ & 0xFFFFFFFFL);
        Island cached = cache.get(key);
        if (cached != null) {
            return cached;
        }
        Island island = createIsland(cellX, cellZ);
        if (cache.size() >= CACHE_LIMIT) {
            cache.clear();
        }
        cache.put(key, island);
        return island;
    }

    /**
     * Todas as ilhas cujo círculo intersecta o retângulo [minX..maxX] x [minZ..maxZ]
     * (inclusivo). Para um chunk, são no máximo algumas ilhas.
     */
    public List<Island> islandsNear(int minX, int minZ, int maxX, int maxZ) {
        int cell = settings.cellSize;
        int firstX = Math.ceilDiv(minX - reach, cell);
        int lastX = Math.floorDiv(maxX + reach, cell);
        int firstZ = Math.ceilDiv(minZ - reach, cell);
        int lastZ = Math.floorDiv(maxZ + reach, cell);

        List<Island> result = new ArrayList<>(2);
        for (int cx = firstX; cx <= lastX; cx++) {
            for (int cz = firstZ; cz <= lastZ; cz++) {
                Island island = islandInCell(cx, cz);
                if (island.intersectsBox(minX, minZ, maxX, maxZ)) {
                    result.add(island);
                }
            }
        }
        return result;
    }

    /** A ilha cujo círculo contém a coluna (x, z), ou {@code null} se for vazio. */
    public Island islandAt(int x, int z) {
        for (Island island : islandsNear(x, z, x, z)) {
            if (island.contains(x, z)) {
                return island;
            }
        }
        return null;
    }

    /**
     * A ilha com o centro mais próximo da coluna (x, z). Procura nas 3x3 células ao
     * redor, o que basta: o centro mais próximo fica a no máximo cerca de
     * {@code cellSize * 0,71 + jitter} blocos, e células duas à frente ficam bem mais longe.
     */
    public Island nearestIsland(int x, int z) {
        int baseX = cellOf(x);
        int baseZ = cellOf(z);
        Island best = null;
        long bestDistance = Long.MAX_VALUE;
        for (int cx = baseX - 1; cx <= baseX + 1; cx++) {
            for (int cz = baseZ - 1; cz <= baseZ + 1; cz++) {
                Island island = islandInCell(cx, cz);
                long distance = island.distanceSqTo(x, z);
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = island;
                }
            }
        }
        return best;
    }

    private Island createIsland(int cx, int cz) {
        if (cx == 0 && cz == 0) {
            int top = IslandSettings.SPAWN_TOP_Y;
            int thickness = IslandSettings.SPAWN_THICKNESS;
            return new Island(0, 0, 0, 0, settings.spawnRadius, thickness,
                    top, top - thickness, Island.SPAWN_LAYER, true, false,
                    hash(cx, cz, SALT_SHAPE));
        }

        int jitter = settings.jitterHalfRange;
        int offsetX = bounded(hash(cx, cz, SALT_OFFSET_X), 2 * jitter + 1) - jitter;
        int offsetZ = bounded(hash(cx, cz, SALT_OFFSET_Z), 2 * jitter + 1) - jitter;
        int centerX = cx * settings.cellSize + offsetX;
        int centerZ = cz * settings.cellSize + offsetZ;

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
