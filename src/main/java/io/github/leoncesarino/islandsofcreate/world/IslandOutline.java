package io.github.leoncesarino.islandsofcreate.world;

/**
 * Contorno irregular de uma ilha, em volta do centro. Java puro e determinístico.
 *
 * <p>O raio nominal da ilha é o raio máximo: nenhuma parte do contorno passa dele.
 * Em cada direção, o contorno fica entre {@link #MIN_FACTOR} e 1 vezes esse raio.
 * Assim a forma fica orgânica (lóbulos, reentrâncias, saliências), como as ilhas
 * de Aether e The End, sem sair do círculo que garante o espaçamento.
 *
 * <p>A distância mínima entre ilhas usa o raio máximo, então vale para qualquer
 * contorno. A distância máxima não é garantida (ver {@link IslandGrid}).
 */
public final class IslandOutline {
    /** Menor fração do raio nominal que o contorno pode ter, em qualquer direção. */
    public static final double MIN_FACTOR = 0.6;

    private static final long SALT_LARGE = 0x51L;
    private static final long SALT_SMALL = 0x52L;

    private IslandOutline() {
    }

    /**
     * Fator do contorno na direção do vetor (dx, dz), a partir do centro, em
     * {@code [MIN_FACTOR, 1]}. Depende só da direção, e é contínuo ao redor do centro.
     */
    public static double factor(long seed, double dx, double dz) {
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len == 0.0) {
            return 1.0;
        }
        double u = dx / len;
        double v = dz / len;
        // Duas escalas de ruído: lóbulos grandes e reentrâncias menores.
        double large = IslandShape.noise2(seed ^ SALT_LARGE, u * 1.4, v * 1.4);
        double small = IslandShape.noise2(seed ^ SALT_SMALL, u * 3.1, v * 3.1);
        double t = Math.max(0.0, Math.min(1.0, 0.5 + 0.55 * large + 0.25 * small));
        return MIN_FACTOR + (1.0 - MIN_FACTOR) * t;
    }
}
