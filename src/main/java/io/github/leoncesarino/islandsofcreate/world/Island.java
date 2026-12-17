package io.github.leoncesarino.islandsofcreate.world;

/**
 * Descrição imutável de uma ilha. Java puro, sem dependência do Minecraft.
 *
 * <p>O {@link #radius()} é o raio máximo (círculo que contém a ilha inteira). O
 * contorno real é irregular e fica entre {@link IslandOutline#MIN_FACTOR} e 1 desse
 * raio, conforme a direção. A grade de espaçamento usa o raio máximo para o limite
 * mínimo e {@code MIN_FACTOR * radius} para o limite máximo.
 *
 * @param cellX      índice da célula da grade no eixo girado da grade
 * @param cellZ      índice da célula da grade no outro eixo
 * @param centerX    x do centro da ilha (mundo)
 * @param centerZ    z do centro da ilha (mundo)
 * @param radius     raio máximo (contorno nunca passa dele), em blocos
 * @param thickness  espessura no centro, em blocos
 * @param topY       y do topo no centro
 * @param bottomY    y da base (ponta do cone) no centro
 * @param layer      0, 1 ou 2 para as camadas baixa, média e alta; {@link #SPAWN_LAYER} na inicial
 * @param spawn      se é a ilha inicial
 * @param hasVillage se o centro da ilha deve receber uma vila
 * @param shapeSeed  seed própria da ilha para o relevo e o contorno
 */
public record Island(
        int cellX, int cellZ,
        int centerX, int centerZ,
        int radius, int thickness,
        int topY, int bottomY,
        int layer,
        boolean spawn,
        boolean hasVillage,
        long shapeSeed) {

    public static final int SPAWN_LAYER = -1;

    /** Distância horizontal ao quadrado até o centro (em long, sem overflow). */
    public long distanceSqTo(int x, int z) {
        long dx = (long) x - centerX;
        long dz = (long) z - centerZ;
        return dx * dx + dz * dz;
    }

    /** Raio real do contorno na direção da coluna (x, z), em blocos. */
    public double outlineRadiusAt(int x, int z) {
        return radius * IslandOutline.factor(shapeSeed, x - centerX, z - centerZ);
    }

    /** Se a coluna (x, z) está dentro do contorno irregular da ilha. */
    public boolean contains(int x, int z) {
        return normalizedDistance(x, z) <= 1.0;
    }

    /**
     * Distância ao centro dividida pelo raio do contorno nessa direção: 0 no centro,
     * 1 na borda real da ilha. Passa de 1 fora dela.
     */
    public double normalizedDistance(int x, int z) {
        return Math.sqrt((double) distanceSqTo(x, z)) / outlineRadiusAt(x, z);
    }

    /** Se o círculo máximo da ilha intersecta o retângulo [minX..maxX] x [minZ..maxZ] (inclusivo). */
    public boolean intersectsBox(int minX, int minZ, int maxX, int maxZ) {
        long nx = Math.max(minX, Math.min(centerX, maxX));
        long nz = Math.max(minZ, Math.min(centerZ, maxZ));
        long dx = nx - centerX;
        long dz = nz - centerZ;
        return dx * dx + dz * dz <= (long) radius * radius;
    }
}
