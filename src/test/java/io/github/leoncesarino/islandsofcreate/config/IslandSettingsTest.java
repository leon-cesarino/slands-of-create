package io.github.leoncesarino.islandsofcreate.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class IslandSettingsTest {

    @Test
    void defaultsAreValid() {
        assertDoesNotThrow(() -> IslandSettings.DEFAULTS.toString());
        assertTrue(IslandSettings.DEFAULTS.minGap < IslandSettings.DEFAULTS.maxGap);
    }

    @Test
    void rejectsMinGreaterThanMax() {
        assertThrows(IllegalArgumentException.class, () ->
                IslandSettings.create(2000, 650, 60, 200, 20, 45, -50, 20, 150, 8, 125, 0.5, 0L));
    }

    @Test
    void rejectsRadiusMinGreaterThanMax() {
        assertThrows(IllegalArgumentException.class, () ->
                IslandSettings.create(650, 2000, 300, 200, 20, 45, -50, 20, 150, 8, 125, 0.5, 0L));
    }

    @Test
    void rejectsLayerOutsideWorld() {
        assertThrows(IllegalArgumentException.class, () ->
                IslandSettings.create(650, 2000, 60, 200, 20, 45, -100, 20, 150, 8, 125, 0.5, 0L));
    }

    @Test
    void rejectsLayerThatWouldPokeThroughTheCeiling() {
        assertThrows(IllegalArgumentException.class, () ->
                IslandSettings.create(650, 2000, 60, 200, 20, 45, -50, 20, 300, 8, 125, 0.5, 0L));
    }

    @Test
    void rejectsVillageFrequencyOutOfRange() {
        assertThrows(IllegalArgumentException.class, () ->
                IslandSettings.create(650, 2000, 60, 200, 20, 45, -50, 20, 150, 8, 125, 1.5, 0L));
    }
}
