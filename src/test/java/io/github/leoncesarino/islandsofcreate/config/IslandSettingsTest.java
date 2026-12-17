package io.github.leoncesarino.islandsofcreate.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import io.github.leoncesarino.islandsofcreate.world.IslandOutline;
import org.junit.jupiter.api.Test;

class IslandSettingsTest {

    @Test
    void defaultsAreValid() {
        assertDoesNotThrow(() -> IslandSettings.DEFAULTS.toString());
        assertTrue(IslandSettings.DEFAULTS.cellSize > 0);
    }

    @Test
    void defaultsGuaranteeNeighborDistanceLimits() {
        IslandSettings s = IslandSettings.DEFAULTS;
        int c = s.cellSize;
        int h = s.jitterHalfRange;
        int j = 2 * h;

        double minEdge = (c - j) - 2.0 * s.maxRadius;
        double maxEdge = Math.hypot(c + j, j) - 2.0 * Math.floor(s.minRadius * IslandOutline.MIN_FACTOR);

        assertTrue(minEdge >= s.minGap, "mínimo borda a borda: " + minEdge);
        assertTrue(maxEdge <= s.maxGap, "máximo borda a borda: " + maxEdge);
    }

    @Test
    void randomizedNeighborsStayInsideLimits() {
        IslandSettings s = IslandSettings.DEFAULTS;
        int c = s.cellSize;
        int h = s.jitterHalfRange;
        Random rnd = new Random(1234);

        for (int i = 0; i < 200_000; i++) {
            int r1 = s.minRadius + rnd.nextInt(s.maxRadius - s.minRadius + 1);
            int r2 = s.minRadius + rnd.nextInt(s.maxRadius - s.minRadius + 1);
            double dx = c + (rnd.nextInt(2 * h + 1) - h) - (rnd.nextInt(2 * h + 1) - h);
            double dz = (rnd.nextInt(2 * h + 1) - h) - (rnd.nextInt(2 * h + 1) - h);
            double edge = Math.hypot(dx, dz) - r1 - r2;
            assertTrue(edge >= s.minGap, "borda a borda " + edge);
            // O limite máximo vale no pior caso de raios; aqui só checamos o piso real.
            assertTrue(Math.hypot(dx, dz) - 2.0 * Math.floor(s.minRadius * IslandOutline.MIN_FACTOR) <= s.maxGap);
        }
    }

    @Test
    void spawnIslandRespectsLimitsAgainstItsNeighbors() {
        IslandSettings s = IslandSettings.DEFAULTS;
        int c = s.cellSize;
        int h = s.jitterHalfRange;

        double min = (c - h) - s.spawnRadius - s.maxRadius;
        double max = Math.hypot(c + h, h) - Math.floor(s.spawnRadius * IslandOutline.MIN_FACTOR)
                - Math.floor(s.minRadius * IslandOutline.MIN_FACTOR);

        assertTrue(min >= s.minGap, "mínimo a partir da ilha inicial: " + min);
        assertTrue(max <= s.maxGap, "máximo a partir da ilha inicial: " + max);
    }

    @Test
    void rejectsMinGreaterThanMax() {
        assertThrows(IllegalArgumentException.class, () ->
                IslandSettings.create(2000, 650, 60, 200, 20, 45, -50, 20, 150, 8, 125, 0.5, 0L));
    }

    @Test
    void rejectsImpossibleGapRange() {
        assertThrows(IllegalArgumentException.class, () ->
                IslandSettings.create(650, 700, 60, 200, 20, 45, -50, 20, 150, 8, 125, 0.5, 0L));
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
    void rejectsOversizedSpawnIsland() {
        assertThrows(IllegalArgumentException.class, () ->
                IslandSettings.create(650, 2000, 60, 200, 20, 45, -50, 20, 150, 8, 900, 0.5, 0L));
    }

    @Test
    void rejectsVillageFrequencyOutOfRange() {
        assertThrows(IllegalArgumentException.class, () ->
                IslandSettings.create(650, 2000, 60, 200, 20, 45, -50, 20, 150, 8, 125, 1.5, 0L));
    }
}
