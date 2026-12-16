package io.github.leoncesarino.islandsofcreate.world;

/**
 * Descrição imutável de uma ilha. Java puro, sem dependência do Minecraft.
 *
 * <p>A forma exata (colinas, penhascos, cone, cavernas) é decidida pelo chunk
 * generator, a partir destes parâmetros e da {@link #shapeSeed()}. A regra é que
 * a forma nunca passa do {@link #radius()} na horizontal, pois o espaçamento
 * entre ilhas é garantido com base nesse raio.
 *
 * @param cellX      índice da célula da grade em x
 * @param cellZ      índice da célula da grade em z
 * @param centerX    x do centro da ilha
 * @param centerZ    z do centro da ilha
 * @param radius     raio máximo na horizontal, em blocos
 * @param thickness  espessura no centro, em blocos ({@code topY - bottomY})
 * @param topY       y do topo no centro
 * @param bottomY    y da base (ponta do cone) no centro; pode ser menor que -64,
 *                   e nesse caso a ilha é cortada no fundo do mundo
 * @param layer      0, 1 ou 2 para as camadas baixa, média e alta; {@link #SPAWN_LAYER} na inicial
 * @param spawn      se é a ilha inicial
 * @param hasVillage se o centro da ilha deve receber uma vila
 * @param shapeSeed  seed própria da ilha para o relevo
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

    /** Se a coluna (x, z) está dentro do círculo de raio {@link #radius()}. */
    public boolean contains(int x, int z) {
        return distanceSqTo(x, z) <= (long) radius * radius;
    }

    /** Distância ao centro dividida pelo raio: 0 no centro, 1 na borda. */
    public double normalizedDistance(int x, int z) {
        return Math.sqrt((double) distanceSqTo(x, z)) / radius;
    }

    /** Se o círculo da ilha intersecta o retângulo [minX..maxX] x [minZ..maxZ] (inclusivo). */
    public boolean intersectsBox(int minX, int minZ, int maxX, int maxZ) {
        long nx = Math.max(minX, Math.min(centerX, maxX));
        long nz = Math.max(minZ, Math.min(centerZ, maxZ));
        long dx = nx - centerX;
        long dz = nz - centerZ;
        return dx * dx + dz * dz <= (long) radius * radius;
    }
}
