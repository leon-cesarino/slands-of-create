package io.github.leoncesarino.islandsofcreate.world;

/**
 * Relevo de uma ilha: topo com colinas, penhascos e saliências na borda, base em
 * cone irregular e pequenas cavernas. Java puro, determinístico a partir de
 * {@link Island#shapeSeed()}.
 *
 * <p>Invariantes (testadas em IslandShapeTest):
 * <ul>
 *   <li>nenhuma coluna fora do círculo de {@link Island#radius()} é sólida;</li>
 *   <li>o topo fica dentro de {@code topY ± (amplitude + queda da borda)};</li>
 *   <li>no centro a base é exatamente {@link Island#bottomY()}, e a base sobe em
 *       direção à borda, até a coluna ficar vazia;</li>
 *   <li>cavernas ficam longe do topo, da base e da borda.</li>
 * </ul>
 */
public final class IslandShape {
    /** Quanto a base sobe até a borda, como fração da espessura. */
    private static final double BASE_RISE = 0.9;
    /** Fração do contorno a partir da qual a base começa a subir (o miolo fica cheio até aí). */
    private static final double CONE_START = 0.5;
    /** Expoente do cone: maior vale = base mais "pontuda" perto da borda. */
    private static final double CONE_EXPONENT = 2.0;
    /** Início da zona de penhasco, como fração do raio. */
    private static final double EDGE_START = 0.75;
    /** Queda extra do topo na borda, além da amplitude das colinas. */
    private static final int CLIFF_DROP = 4;
    /** Margem mínima entre o topo/base e uma caverna. */
    private static final int CAVE_MARGIN = 4;
    /** Limite de cavernas: não entram perto da borda. */
    private static final double CAVE_MAX_NORMALIZED = 0.85;
    /** Valor de ruído acima do qual há caverna. */
    private static final double CAVE_THRESHOLD = 0.6;

    private static final long SALT_HILLS = 0x11L;
    private static final long SALT_LOBES = 0x22L;
    private static final long SALT_BASE = 0x33L;
    private static final long SALT_CAVE = 0x44L;

    private IslandShape() {
    }

    /** Amplitude das colinas do topo, em blocos (2 a 8, cresce com o raio). */
    public static int hillAmplitude(Island island) {
        return Math.max(2, Math.min(8, island.radius() / 25));
    }

    /** y do topo sólido da coluna (x, z). Pode ser menor que a base na borda, e a coluna fica vazia. */
    public static int topY(Island island, int x, int z) {
        double n = island.normalizedDistance(x, z);
        double amp = hillAmplitude(island);
        double edge = smoothstep(EDGE_START, 1.0, n);
        double hills = noise2(island.shapeSeed() ^ SALT_HILLS, x / 24.0, z / 24.0) * amp * (1.0 - edge);
        double cliff = -edge * (amp + CLIFF_DROP);
        double lobes = noise2(island.shapeSeed() ^ SALT_LOBES, x / 9.0, z / 9.0) * 3.0 * edge;
        return island.topY() + (int) Math.round(hills + cliff + lobes);
    }

    /** y da base sólida da coluna (x, z): cone que sobe até a borda, com contorno irregular. */
    public static int bottomY(Island island, int x, int z) {
        double n = island.normalizedDistance(x, z);
        // Miolo quase cheio: a base só começa a subir depois de CONE_START do contorno.
        double t = Math.max(0.0, Math.min(1.0, (n - CONE_START) / (1.0 - CONE_START)));
        double rise = BASE_RISE * island.thickness() * Math.pow(t, CONE_EXPONENT);
        double irregular = noise2(island.shapeSeed() ^ SALT_BASE, x / 11.0, z / 11.0) * 3.0 * t;
        return island.bottomY() + (int) Math.round(rise + irregular);
    }

    /** Se o bloco (x, y, z) faz parte da ilha, contando as cavernas como vazio. */
    public static boolean isSolid(Island island, int x, int y, int z) {
        if (!island.contains(x, z)) {
            return false;
        }
        int bottom = bottomY(island, x, z);
        int top = topY(island, x, z);
        if (y < bottom || y > top) {
            return false;
        }
        return !isCave(island, x, y, z);
    }

    /**
     * y do primeiro bloco livre acima do topo da coluna (x, z), que é o valor que
     * um heightmap usa. Se a coluna está vazia, devolve {@code worldMinY}.
     */
    public static int surfaceHeight(Island island, int x, int z, int worldMinY) {
        if (!island.contains(x, z)) {
            return worldMinY;
        }
        int top = topY(island, x, z);
        if (!isSolid(island, x, top, z)) {
            return worldMinY;
        }
        return top + 1;
    }

    /** Se (x, y, z) é uma caverna escavada dentro da ilha. Só olha para blocos já dentro dela. */
    public static boolean isCave(Island island, int x, int y, int z) {
        int bottom = bottomY(island, x, z);
        int top = topY(island, x, z);
        if (y < bottom + CAVE_MARGIN || y > top - CAVE_MARGIN) {
            return false;
        }
        if (island.normalizedDistance(x, z) > CAVE_MAX_NORMALIZED) {
            return false;
        }
        double v = noise3(island.shapeSeed() ^ SALT_CAVE, x / 10.0, y / 8.0, z / 10.0);
        return v > CAVE_THRESHOLD;
    }

    private static double smoothstep(double a, double b, double x) {
        double t = Math.max(0.0, Math.min(1.0, (x - a) / (b - a)));
        return t * t * (3.0 - 2.0 * t);
    }

    /** Ruído de valor 2D em [-1, 1]. */
    static double noise2(long seed, double x, double z) {
        long x0 = (long) Math.floor(x);
        long z0 = (long) Math.floor(z);
        double u = fade(x - x0);
        double v = fade(z - z0);
        double a = lattice(seed, x0, z0);
        double b = lattice(seed, x0 + 1, z0);
        double c = lattice(seed, x0, z0 + 1);
        double d = lattice(seed, x0 + 1, z0 + 1);
        return lerp(lerp(a, b, u), lerp(c, d, u), v);
    }

    /** Ruído de valor 3D em [-1, 1]. */
    static double noise3(long seed, double x, double y, double z) {
        long x0 = (long) Math.floor(x);
        long y0 = (long) Math.floor(y);
        long z0 = (long) Math.floor(z);
        double u = fade(x - x0);
        double v = fade(y - y0);
        double w = fade(z - z0);
        double c00 = lerp(lattice3(seed, x0, y0, z0), lattice3(seed, x0 + 1, y0, z0), u);
        double c10 = lerp(lattice3(seed, x0, y0 + 1, z0), lattice3(seed, x0 + 1, y0 + 1, z0), u);
        double c01 = lerp(lattice3(seed, x0, y0, z0 + 1), lattice3(seed, x0 + 1, y0, z0 + 1), u);
        double c11 = lerp(lattice3(seed, x0, y0 + 1, z0 + 1), lattice3(seed, x0 + 1, y0 + 1, z0 + 1), u);
        return lerp(lerp(c00, c10, v), lerp(c01, c11, v), w);
    }

    private static double lattice(long seed, long x, long z) {
        long h = mix(seed ^ mix(x * 0x9E3779B97F4A7C15L) ^ mix(z * 0xC2B2AE3D27D4EB4FL + 0x1234567L));
        return ((h >>> 11) * 0x1.0p-53) * 2.0 - 1.0;
    }

    private static double lattice3(long seed, long x, long y, long z) {
        long h = mix(seed ^ mix(x * 0x9E3779B97F4A7C15L) ^ mix(y * 0xC2B2AE3D27D4EB4FL + 0x7654321L)
                ^ mix(z * 0x165667B19E3779F9L + 0x89ABCDEL));
        return ((h >>> 11) * 0x1.0p-53) * 2.0 - 1.0;
    }

    private static double fade(double t) {
        return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    /** Finalizador do SplitMix64. */
    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
