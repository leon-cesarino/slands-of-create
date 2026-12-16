package io.github.leoncesarino.islandsofcreate.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.leoncesarino.islandsofcreate.config.IslandSettings;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class IslandGridTest {
    private static final long[] SEEDS = {0L, 1L, -1L, 12345L, 987654321987L, Long.MAX_VALUE, Long.MIN_VALUE};
    private static final int RANGE = 12;

    private static double edgeDistance(Island a, Island b) {
        return Math.sqrt((double) a.distanceSqTo(b.centerX(), b.centerZ())) - a.radius() - b.radius();
    }

    @Test
    void sameSeedGivesSameIslandsInAnyOrder() {
        IslandSettings s = IslandSettings.DEFAULTS;
        IslandGrid first = new IslandGrid(42L, s);
        IslandGrid second = new IslandGrid(42L, s);

        List<Island> forward = new ArrayList<>();
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                forward.add(first.islandInCell(x, z));
            }
        }
        // Ordem inversa, em outra instância: nada pode depender de quem foi pedido antes.
        int index = forward.size() - 1;
        for (int x = 5; x >= -5; x--) {
            for (int z = 5; z >= -5; z--) {
                assertEquals(forward.get(index), second.islandInCell(x, z));
                index--;
            }
        }
    }

    /**
     * Valores fixos: se este teste quebrar, o algoritmo mudou e todos os mundos já
     * gerados ficariam com ilhas em lugares diferentes. Só atualize de propósito.
     */
    @Test
    void islandsMatchPinnedReferenceValues() {
        IslandGrid grid = new IslandGrid(12345L, IslandSettings.DEFAULTS);

        assertEquals(new Island(1, 0, 1372, 123, 116, 36, 45, 9, 1, false, false, 8047774578950598637L),
                grid.islandInCell(1, 0));
        assertEquals(new Island(-2, 3, -3186, 4505, 198, 43, 34, -9, 1, false, false, -4266854570162693478L),
                grid.islandInCell(-2, 3));
    }

    @Test
    void differentSeedsAndOffsetsGiveDifferentIslands() {
        IslandSettings s = IslandSettings.DEFAULTS;
        IslandSettings shifted = IslandSettings.create(650, 2000, 60, 200, 20, 45, -50, 20, 150, 8, 125, 0.5, 1L);

        Island base = new IslandGrid(42L, s).islandInCell(3, -2);
        assertNotEquals(base, new IslandGrid(43L, s).islandInCell(3, -2));
        assertNotEquals(base, new IslandGrid(42L, shifted).islandInCell(3, -2));
    }

    @Test
    void spawnIslandIsAtOriginWithFixedShape() {
        for (long seed : SEEDS) {
            IslandSettings s = IslandSettings.DEFAULTS;
            Island spawn = new IslandGrid(seed, s).islandInCell(0, 0);

            assertTrue(spawn.spawn());
            assertEquals(0, spawn.centerX());
            assertEquals(0, spawn.centerZ());
            assertEquals(s.spawnRadius, spawn.radius());
            assertEquals(IslandSettings.SPAWN_TOP_Y, spawn.topY());
            assertEquals(IslandSettings.SPAWN_THICKNESS, spawn.thickness());
            assertEquals(spawn.topY() - spawn.thickness(), spawn.bottomY());
            assertFalse(spawn.hasVillage());
            assertTrue(spawn.thickness() > s.maxThickness, "a ilha inicial é a mais espessa");
        }
    }

    @Test
    void onlyTheOriginCellIsTheSpawnIsland() {
        IslandGrid grid = new IslandGrid(7L, IslandSettings.DEFAULTS);
        for (int x = -RANGE; x <= RANGE; x++) {
            for (int z = -RANGE; z <= RANGE; z++) {
                assertEquals(x == 0 && z == 0, grid.islandInCell(x, z).spawn());
            }
        }
    }

    @Test
    void islandPropertiesStayInsideConfiguredRanges() {
        IslandSettings s = IslandSettings.DEFAULTS;
        int[] layers = {s.layerLow, s.layerMid, s.layerHigh};

        for (long seed : SEEDS) {
            IslandGrid grid = new IslandGrid(seed, s);
            for (int x = -RANGE; x <= RANGE; x++) {
                for (int z = -RANGE; z <= RANGE; z++) {
                    if (x == 0 && z == 0) {
                        continue;
                    }
                    Island island = grid.islandInCell(x, z);
                    assertTrue(island.radius() >= s.minRadius && island.radius() <= s.maxRadius);
                    assertTrue(island.thickness() >= s.minThickness && island.thickness() <= s.maxThickness);
                    assertTrue(island.layer() >= 0 && island.layer() < 3);

                    int centerY = island.topY() - island.thickness() / 2;
                    assertTrue(Math.abs(centerY - layers[island.layer()]) <= s.layerVariation,
                            "altura central fora da camada: " + island);
                    assertEquals(island.topY() - island.thickness(), island.bottomY());
                    assertTrue(island.topY() < IslandSettings.WORLD_MAX_Y);

                    assertTrue(Math.abs(island.centerX() - x * s.cellSize) <= s.jitterHalfRange);
                    assertTrue(Math.abs(island.centerZ() - z * s.cellSize) <= s.jitterHalfRange);
                }
            }
        }
    }

    @Test
    void allThreeLayersAreUsed() {
        IslandGrid grid = new IslandGrid(99L, IslandSettings.DEFAULTS);
        int[] counts = new int[3];
        for (int x = -RANGE; x <= RANGE; x++) {
            for (int z = -RANGE; z <= RANGE; z++) {
                if (x != 0 || z != 0) {
                    counts[grid.islandInCell(x, z).layer()]++;
                }
            }
        }
        int total = counts[0] + counts[1] + counts[2];
        for (int count : counts) {
            // Distribuição uniforme esperada: 1/3 cada, com folga larga.
            assertTrue(count > total / 6 && count < total / 2, "camadas desbalanceadas: "
                    + counts[0] + "/" + counts[1] + "/" + counts[2]);
        }
    }

    @Test
    void orthogonalNeighborsRespectMinAndMaxDistance() {
        IslandSettings s = IslandSettings.DEFAULTS;
        for (long seed : SEEDS) {
            IslandGrid grid = new IslandGrid(seed, s);
            for (int x = -RANGE; x <= RANGE; x++) {
                for (int z = -RANGE; z <= RANGE; z++) {
                    Island island = grid.islandInCell(x, z);
                    double east = edgeDistance(island, grid.islandInCell(x + 1, z));
                    double north = edgeDistance(island, grid.islandInCell(x, z + 1));
                    for (double edge : new double[]{east, north}) {
                        assertTrue(edge >= s.minGap, "perto demais (" + edge + ") em " + island);
                        assertTrue(edge <= s.maxGap, "longe demais (" + edge + ") em " + island);
                    }
                }
            }
        }
    }

    @Test
    void noIslandIsCloserThanMinimumToAnyOther() {
        IslandSettings s = IslandSettings.DEFAULTS;
        IslandGrid grid = new IslandGrid(2024L, s);
        List<Island> all = new ArrayList<>();
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                all.add(grid.islandInCell(x, z));
            }
        }
        for (int i = 0; i < all.size(); i++) {
            for (int j = i + 1; j < all.size(); j++) {
                double edge = edgeDistance(all.get(i), all.get(j));
                assertTrue(edge >= s.minGap, "ilhas a " + edge + " blocos: " + all.get(i) + " e " + all.get(j));
            }
        }
    }

    @Test
    void nearestIslandToSpawnIsFarEnough() {
        IslandSettings s = IslandSettings.DEFAULTS;
        for (long seed : SEEDS) {
            IslandGrid grid = new IslandGrid(seed, s);
            Island spawn = grid.islandInCell(0, 0);
            for (int x = -4; x <= 4; x++) {
                for (int z = -4; z <= 4; z++) {
                    if (x == 0 && z == 0) {
                        continue;
                    }
                    double edge = edgeDistance(spawn, grid.islandInCell(x, z));
                    assertTrue(edge >= s.minGap, "ilha a " + edge + " blocos da inicial");
                }
            }
        }
    }

    @Test
    void islandsNearMatchesBruteForce() {
        IslandGrid grid = new IslandGrid(555L, IslandSettings.DEFAULTS);
        Random rnd = new Random(1);

        for (int i = 0; i < 2000; i++) {
            int minX = rnd.nextInt(30000) - 15000;
            int minZ = rnd.nextInt(30000) - 15000;
            int maxX = minX + rnd.nextInt(64);
            int maxZ = minZ + rnd.nextInt(64);

            List<Island> expected = new ArrayList<>();
            int cx0 = grid.cellOf(minX) - 3;
            int cz0 = grid.cellOf(minZ) - 3;
            for (int cx = cx0; cx <= cx0 + 7; cx++) {
                for (int cz = cz0; cz <= cz0 + 7; cz++) {
                    Island island = grid.islandInCell(cx, cz);
                    if (island.intersectsBox(minX, minZ, maxX, maxZ)) {
                        expected.add(island);
                    }
                }
            }
            List<Island> actual = grid.islandsNear(minX, minZ, maxX, maxZ);
            assertEquals(expected.size(), actual.size(), "caixa " + minX + "," + minZ);
            assertTrue(actual.containsAll(expected));
        }
    }

    @Test
    void islandAtIsConsistentWithContains() {
        IslandGrid grid = new IslandGrid(31337L, IslandSettings.DEFAULTS);
        Random rnd = new Random(2);
        int hits = 0;
        for (int i = 0; i < 20000; i++) {
            int x = rnd.nextInt(8000) - 4000;
            int z = rnd.nextInt(8000) - 4000;
            Island found = grid.islandAt(x, z);
            if (found == null) {
                for (int cx = grid.cellOf(x) - 2; cx <= grid.cellOf(x) + 2; cx++) {
                    for (int cz = grid.cellOf(z) - 2; cz <= grid.cellOf(z) + 2; cz++) {
                        assertFalse(grid.islandInCell(cx, cz).contains(x, z), "ilha ignorada em " + x + "," + z);
                    }
                }
            } else {
                assertTrue(found.contains(x, z));
                hits++;
            }
        }
        assertTrue(hits > 0, "nenhuma coluna caiu em ilha");
    }

    @Test
    void islandAtOriginIsTheSpawnIslandAndFarAwayIsVoid() {
        IslandGrid grid = new IslandGrid(1L, IslandSettings.DEFAULTS);
        assertTrue(grid.islandAt(0, 0).spawn());
        assertTrue(grid.islandAt(124, 0).spawn());
        assertNull(grid.islandAt(300, 0), "entre a ilha inicial e as vizinhas é vazio");
    }

    @Test
    void nearestIslandIsReallyTheNearest() {
        IslandGrid grid = new IslandGrid(8L, IslandSettings.DEFAULTS);
        Random rnd = new Random(3);
        for (int i = 0; i < 3000; i++) {
            int x = rnd.nextInt(20000) - 10000;
            int z = rnd.nextInt(20000) - 10000;
            Island nearest = grid.nearestIsland(x, z);
            assertNotNull(nearest);
            long best = nearest.distanceSqTo(x, z);
            for (int cx = grid.cellOf(x) - 3; cx <= grid.cellOf(x) + 3; cx++) {
                for (int cz = grid.cellOf(z) - 3; cz <= grid.cellOf(z) + 3; cz++) {
                    assertTrue(grid.islandInCell(cx, cz).distanceSqTo(x, z) >= best);
                }
            }
        }
    }

    @Test
    void villagesFollowFrequencyAndSizeRules() {
        IslandSettings none = IslandSettings.create(650, 2000, 60, 200, 20, 45, -50, 20, 150, 8, 125, 0.0, 0L);
        IslandSettings all = IslandSettings.create(650, 2000, 60, 200, 20, 45, -50, 20, 150, 8, 125, 1.0, 0L);
        IslandSettings half = IslandSettings.DEFAULTS;

        IslandGrid noneGrid = new IslandGrid(5L, none);
        IslandGrid allGrid = new IslandGrid(5L, all);
        IslandGrid halfGrid = new IslandGrid(5L, half);

        int eligible = 0;
        int withVillage = 0;
        for (int x = -30; x <= 30; x++) {
            for (int z = -30; z <= 30; z++) {
                if (x == 0 && z == 0) {
                    continue;
                }
                Island noVillage = noneGrid.islandInCell(x, z);
                Island every = allGrid.islandInCell(x, z);
                Island some = halfGrid.islandInCell(x, z);

                assertFalse(noVillage.hasVillage());
                boolean big = every.radius() >= IslandSettings.VILLAGE_MIN_RADIUS;
                assertEquals(big, every.hasVillage(), "frequência 1 deve dar vila em toda ilha grande");
                if (!big) {
                    assertFalse(some.hasVillage(), "ilha pequena não recebe vila");
                } else {
                    eligible++;
                    if (some.hasVillage()) {
                        withVillage++;
                    }
                }
            }
        }
        double ratio = (double) withVillage / eligible;
        assertTrue(ratio > 0.42 && ratio < 0.58, "proporção de vilas com frequência 0,5: " + ratio);
    }

    @Test
    void worksAtVeryLargeCoordinates() {
        IslandGrid grid = new IslandGrid(77L, IslandSettings.DEFAULTS);
        int far = 29_999_000;
        Island island = grid.islandAt(far, -far) == null ? grid.nearestIsland(far, -far) : grid.islandAt(far, -far);
        assertNotNull(island);
        assertTrue(Math.abs((long) island.centerX() - far) < 3000);
        assertTrue(Math.abs((long) island.centerZ() + far) < 3000);
        assertTrue(grid.islandsNear(far, -far, far + 15, -far + 15).size() <= 4);
    }

    @Test
    void islandIntersectsBoxEdgeCases() {
        Island island = new Island(1, 1, 100, 100, 50, 30, 20, -10, 1, false, false, 0L);
        assertTrue(island.intersectsBox(100, 100, 100, 100));
        assertTrue(island.intersectsBox(150, 100, 200, 100), "toca na borda");
        assertFalse(island.intersectsBox(151, 100, 200, 100));
        assertFalse(island.intersectsBox(0, 0, 10, 10));
        assertTrue(island.intersectsBox(0, 0, 200, 200), "caixa contém a ilha");
        assertTrue(island.contains(150, 100));
        assertFalse(island.contains(151, 100));
    }
}
