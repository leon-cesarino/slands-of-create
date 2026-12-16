package io.github.leoncesarino.islandsofcreate.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LandBiomeTest {

    @Test
    void picksVanillaStyleBiomesForTypicalClimates() {
        assertEquals(LandBiome.SNOWY_PLAINS, LandBiome.select(-0.8, -0.8));
        assertEquals(LandBiome.TAIGA, LandBiome.select(-0.8, 0.8));
        assertEquals(LandBiome.PLAINS, LandBiome.select(-0.3, -0.2));
        assertEquals(LandBiome.FOREST, LandBiome.select(0.0, 0.0));
        assertEquals(LandBiome.BIRCH_FOREST, LandBiome.select(0.0, 0.2));
        assertEquals(LandBiome.SAVANNA, LandBiome.select(0.4, -0.8));
        assertEquals(LandBiome.JUNGLE, LandBiome.select(0.4, 0.8));
        assertEquals(LandBiome.DESERT, LandBiome.select(0.9, 0.0));
    }

    @Test
    void stepsAreInclusiveOnTheUpperLevel() {
        assertEquals(LandBiome.PLAINS, LandBiome.select(-0.45, -0.35));
        assertEquals(LandBiome.SNOWY_PLAINS, LandBiome.select(-0.4500001, -0.3500001));
    }

    @Test
    void handlesValuesOutsideTheUsualRange() {
        assertEquals(LandBiome.SNOWY_PLAINS, LandBiome.select(-5.0, -5.0));
        assertEquals(LandBiome.DESERT, LandBiome.select(5.0, 5.0));
        assertEquals(LandBiome.TAIGA, LandBiome.select(-5.0, 5.0));
    }

    @Test
    void everyBiomeTypeIsReachable() {
        Set<LandBiome> seen = EnumSet.noneOf(LandBiome.class);
        for (double t = -1.2; t <= 1.2; t += 0.05) {
            for (double h = -1.2; h <= 1.2; h += 0.05) {
                seen.add(LandBiome.select(t, h));
            }
        }
        assertEquals(LandBiome.values().length, seen.size(), "tipos alcançáveis: " + seen);
    }

    @Test
    void slotNamesAreUniqueLowercaseAndIncludePlains() {
        Set<String> slots = new HashSet<>();
        for (LandBiome type : LandBiome.values()) {
            String slot = type.slot();
            assertTrue(slot.equals(slot.toLowerCase()), slot);
            assertTrue(slots.add(slot), "slot repetido: " + slot);
        }
        assertTrue(slots.contains("plains"));
    }
}
