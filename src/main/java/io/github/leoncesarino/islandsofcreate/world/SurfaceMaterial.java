package io.github.leoncesarino.islandsofcreate.world;

/**
 * Material da superfície de uma ilha, escolhido pelo tipo de bioma de terra.
 * Java puro: o chunk generator converte cada material em blocos.
 */
public enum SurfaceMaterial {
    GRASS,
    SNOW,
    SAND;

    /** Quantos blocos, contando o topo, recebem o material de superfície. */
    public static final int TOP_DEPTH = 3;

    public static SurfaceMaterial forBiome(LandBiome biome) {
        return switch (biome) {
            case SNOWY_PLAINS, SNOWY_TAIGA -> SNOW;
            case DESERT -> SAND;
            default -> GRASS;
        };
    }
}
