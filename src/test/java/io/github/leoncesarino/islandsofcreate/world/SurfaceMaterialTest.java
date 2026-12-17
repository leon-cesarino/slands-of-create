package io.github.leoncesarino.islandsofcreate.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SurfaceMaterialTest {

    @Test
    void everyLandBiomeHasASurfaceMaterial() {
        for (LandBiome biome : LandBiome.values()) {
            assertTrue(SurfaceMaterial.forBiome(biome) != null, "sem material para " + biome);
        }
    }

    @Test
    void snowyAndDesertBiomesGetTheirOwnSurface() {
        assertEquals(SurfaceMaterial.SNOW, SurfaceMaterial.forBiome(LandBiome.SNOWY_PLAINS));
        assertEquals(SurfaceMaterial.SNOW, SurfaceMaterial.forBiome(LandBiome.SNOWY_TAIGA));
        assertEquals(SurfaceMaterial.SAND, SurfaceMaterial.forBiome(LandBiome.DESERT));
    }

    @Test
    void temperateBiomesGetGrass() {
        assertEquals(SurfaceMaterial.GRASS, SurfaceMaterial.forBiome(LandBiome.PLAINS));
        assertEquals(SurfaceMaterial.GRASS, SurfaceMaterial.forBiome(LandBiome.JUNGLE));
        assertEquals(SurfaceMaterial.GRASS, SurfaceMaterial.forBiome(LandBiome.SAVANNA));
    }

    @Test
    void topDepthIsPositive() {
        assertTrue(SurfaceMaterial.TOP_DEPTH >= 1);
    }
}
