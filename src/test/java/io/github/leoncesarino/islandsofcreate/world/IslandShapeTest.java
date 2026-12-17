package io.github.leoncesarino.islandsofcreate.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.leoncesarino.islandsofcreate.config.IslandSettings;
import java.util.Random;
import org.junit.jupiter.api.Test;

class IslandShapeTest {

    private static Island sampleIsland(long seed, int radius, int thickness) {
        // Ilha com centro na origem, para os testes não dependerem da grade.
        return new Island(0, 0, 0, 0, radius, thickness, 40, 40 - thickness, 1, false, false, seed);
    }

    @Test
    void centerBottomIsExactlyTheConeTip() {
        for (long seed : new long[]{1L, 99L, -7L}) {
            Island island = sampleIsland(seed, 120, 40);
            assertEquals(island.bottomY(), IslandShape.bottomY(island, 0, 0));
        }
    }

    @Test
    void noSolidColumnOutsideTheRadius() {
        Island island = sampleIsland(3L, 90, 30);
        for (int x = -150; x <= 150; x++) {
            for (int z = -150; z <= 150; z++) {
                if (!island.contains(x, z)) {
                    for (int y = 0; y < 80; y++) {
                        assertFalse(IslandShape.isSolid(island, x, y, z));
                    }
                }
            }
        }
    }

    @Test
    void topStaysWithinHillAndCliffBounds() {
        Island island = sampleIsland(5L, 150, 40);
        int amp = IslandShape.hillAmplitude(island);
        for (int x = -150; x <= 150; x += 3) {
            for (int z = -150; z <= 150; z += 3) {
                if (island.contains(x, z)) {
                    int top = IslandShape.topY(island, x, z);
                    assertTrue(top <= island.topY() + amp + 3, "topo alto demais: " + top);
                    assertTrue(top >= island.topY() - amp - 4 - 3, "topo baixo demais: " + top);
                }
            }
        }
    }

    @Test
    void interiorIsNotFlat() {
        Island island = sampleIsland(11L, 150, 40);
        int min = Integer.MAX_VALUE;
        int max = Integer.MIN_VALUE;
        for (int x = -50; x <= 50; x++) {
            for (int z = -50; z <= 50; z++) {
                int top = IslandShape.topY(island, x, z);
                min = Math.min(min, top);
                max = Math.max(max, top);
            }
        }
        assertTrue(max - min >= 2, "topo plano demais: " + min + ".." + max);
    }

    @Test
    void baseRisesTowardTheEdgeAndTheRimIsThin() {
        for (long seed : new long[]{2L, 20L, 200L}) {
            Island island = sampleIsland(seed, 100, 35);
            int nearCenter = IslandShape.bottomY(island, 5, 0);
            int midway = IslandShape.bottomY(island, 60, 0);
            assertTrue(nearCenter <= midway, "base deveria subir: " + nearCenter + " > " + midway);

            // Na borda sobra só uma saliência fina (no máximo 2 blocos), nunca uma parede.
            for (int x = 0; x <= 100; x++) {
                if (island.normalizedDistance(x, 0) >= 1.0) {
                    int top = IslandShape.topY(island, x, 0);
                    int bottom = IslandShape.bottomY(island, x, 0);
                    assertTrue(top - bottom <= 2, "borda grossa demais em x=" + x
                            + " (topo " + top + ", base " + bottom + ")");
                }
            }
        }
    }

    @Test
    void solidColumnsHaveBottomAboveTheConeTip() {
        Island island = sampleIsland(8L, 120, 40);
        for (int x = -100; x <= 100; x += 4) {
            for (int z = -100; z <= 100; z += 4) {
                if (island.contains(x, z)) {
                    assertTrue(IslandShape.bottomY(island, x, z) >= island.bottomY(),
                            "base abaixo da ponta do cone em " + x + "," + z);
                }
            }
        }
    }

    @Test
    void cavesAreRareAndStayAwayFromSurfaces() {
        Island island = sampleIsland(42L, 150, 45);
        int solid = 0;
        int caves = 0;
        for (int x = -120; x <= 120; x++) {
            for (int z = -120; z <= 120; z++) {
                if (!island.contains(x, z)) {
                    continue;
                }
                int bottom = IslandShape.bottomY(island, x, z);
                int top = IslandShape.topY(island, x, z);
                for (int y = bottom; y <= top; y++) {
                    if (IslandShape.isCave(island, x, y, z)) {
                        caves++;
                        assertTrue(y >= bottom + 4 && y <= top - 4, "caverna encostada no topo ou na base");
                    }
                    solid++;
                }
            }
        }
        double ratio = (double) caves / solid;
        assertTrue(ratio > 0.0005 && ratio < 0.08, "fração de cavernas fora do esperado: " + ratio);
    }

    @Test
    void isSolidMatchesItsParts() {
        Island island = sampleIsland(17L, 110, 38);
        Random rnd = new Random(4);
        for (int i = 0; i < 20000; i++) {
            int x = rnd.nextInt(260) - 130;
            int z = rnd.nextInt(260) - 130;
            int y = rnd.nextInt(120) - 40;
            boolean expected = island.contains(x, z)
                    && y >= IslandShape.bottomY(island, x, z)
                    && y <= IslandShape.topY(island, x, z)
                    && !IslandShape.isCave(island, x, y, z);
            assertEquals(expected, IslandShape.isSolid(island, x, y, z));
        }
    }

    @Test
    void isDeterministic() {
        Island a = sampleIsland(123L, 130, 42);
        Island b = sampleIsland(123L, 130, 42);
        for (int x = -60; x <= 60; x += 2) {
            for (int z = -60; z <= 60; z += 2) {
                assertEquals(IslandShape.topY(a, x, z), IslandShape.topY(b, x, z));
                assertEquals(IslandShape.bottomY(a, x, z), IslandShape.bottomY(b, x, z));
            }
        }
    }

    @Test
    void surfaceHeightIsTheFirstFreeBlockAboveTheTop() {
        Island island = sampleIsland(21L, 120, 40);
        int worldMin = -64;
        for (int x = -100; x <= 100; x += 5) {
            for (int z = -100; z <= 100; z += 5) {
                int height = IslandShape.surfaceHeight(island, x, z, worldMin);
                if (island.contains(x, z) && IslandShape.isSolid(island, x, IslandShape.topY(island, x, z), z)) {
                    assertEquals(IslandShape.topY(island, x, z) + 1, height);
                    assertFalse(IslandShape.isSolid(island, x, height, z));
                } else {
                    assertEquals(worldMin, height, "coluna vazia em " + x + "," + z);
                }
            }
        }
    }

    @Test
    void spawnSurfaceIsNearTheConfiguredTop() {
        for (long seed : new long[]{1L, 42L, 999L, -5L}) {
            IslandGrid grid = new IslandGrid(seed, IslandSettings.DEFAULTS);
            Island spawn = grid.islandInCell(0, 0);
            int height = IslandShape.surfaceHeight(spawn, 0, 0, -64);
            int amp = IslandShape.hillAmplitude(spawn);
            assertTrue(Math.abs(height - (IslandSettings.SPAWN_TOP_Y + 1)) <= amp + 1,
                    "spawn fora da faixa: " + height + " (seed " + seed + ")");
        }
    }

    @Test
    void worksWithRealGridIslands() {
        IslandGrid grid = new IslandGrid(31L, IslandSettings.DEFAULTS);
        Island spawn = grid.islandInCell(0, 0);
        assertTrue(IslandShape.topY(spawn, 0, 0) >= spawn.topY() - 12);
        assertTrue(IslandShape.bottomY(spawn, 0, 0) == spawn.bottomY());
    }
}
