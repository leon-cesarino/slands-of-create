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

    /** Limite inferior do espaço entre duas ilhas: distância entre centros menos os raios máximos. */
    private static double edgeDistance(Island a, Island b) {
        return Math.sqrt((double) a.distanceSqTo(b.centerX(), b.centerZ())) - a.radius() - b.radius();
    }

    /** Limite superior do espaço real: o contorno nunca fica abaixo de MIN_FACTOR * raio. */
    private static double maxEdgeDistance(Island a, Island b) {
        double min = IslandOutline.MIN_FACTOR;
        return Math.sqrt((double) a.distanceSqTo(b.centerX(), b.centerZ()))
                - min * (a.radius() + b.radius());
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
        assertEquals(PINNED_A, grid.islandInCell(1, 0));
        assertEquals(PINNED_B, grid.islandInCell(-2, 3));
    }

    // Valores fixos da versão com ilhas orgânicas e grade girada.
    private static final Island PINNED_A = new Island(1, 0, 1551, -400, 116, 36, 45, 9, 1, false, false, 8047774578950598637L);
    private static final Island PINNED_B = new Island(-2, 3, -1281, 5446, 198, 43, 34, -9, 1, false, false, -4266854570162693478L);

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

                    double[] c = grid.cellCenterWorld(x, z);
                    double offset = Math.hypot(island.centerX() - c[0], island.centerZ() - c[1]);
                    assertTrue(offset <= s.jitterHalfRange * Math.sqrt(2) + 1, "deslocamento " + offset);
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
            assertTrue(count > total / 6 && count < total / 2, "camadas desbalanceadas: "
                    + counts[0] + "/" + counts[1] + "/" + counts[2]);
        }
    }

    @Test
    void latticeNeighborsRespectMinAndMaxDistance() {
        IslandSettings s = IslandSettings.DEFAULTS;
        for (long seed : SEEDS) {
            IslandGrid grid = new IslandGrid(seed, s);
            for (int x = -RANGE; x <= RANGE; x++) {
                for (int z = -RANGE; z <= RANGE; z++) {
                    Island island = grid.islandInCell(x, z);
                    Island east = grid.islandInCell(x + 1, z);
                    Island north = grid.islandInCell(x, z + 1);
                    for (Island other : new Island[]{east, north}) {
                        double min = edgeDistance(island, other);
                        double max = maxEdgeDistance(island, other);
                        assertTrue(min >= s.minGap, "perto demais (" + min + ") em " + island);
                        assertTrue(max <= s.maxGap, "longe demais (" + max + ") em " + island);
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
            int cx0 = grid.cellX(minX, minZ) - 4;
            int cz0 = grid.cellZ(minX, minZ) - 4;
            for (int cx = cx0; cx <= cx0 + 8; cx++) {
                for (int cz = cz0; cz <= cz0 + 8; cz++) {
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
                for (int cx = grid.cellX(x, z) - 2; cx <= grid.cellX(x, z) + 2; cx++) {
                    for (int cz = grid.cellZ(x, z) - 2; cz <= grid.cellZ(x, z) + 2; cz++) {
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
    void islandAtOriginIsTheSpawnIslandAndNearbyVoidIsEmpty() {
        IslandGrid grid = new IslandGrid(1L, IslandSettings.DEFAULTS);
        assertTrue(grid.islandAt(0, 0).spawn());
        assertTrue(grid.islandAt(60, 0).spawn());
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
            for (int cx = grid.cellX(x, z) - 3; cx <= grid.cellX(x, z) + 3; cx++) {
                for (int cz = grid.cellZ(x, z) - 3; cz <= grid.cellZ(x, z) + 3; cz++) {
                    assertTrue(grid.islandInCell(cx, cz).distanceSqTo(x, z) >= best);
                }
            }
        }
    }

    @Test
    void islandsAreOrganicNotDiscs() {
        int organic = 0;
        int total = 0;
        for (long seed : SEEDS) {
            IslandGrid grid = new IslandGrid(seed, IslandSettings.DEFAULTS);
            for (int x = -4; x <= 4; x++) {
                for (int z = -4; z <= 4; z++) {
                    Island island = grid.islandInCell(x, z);
                    double min = Double.MAX_VALUE;
                    double max = 0;
                    for (int i = 0; i < 64; i++) {
                        double a = i * Math.PI / 32.0;
                        double r = island.outlineRadiusAt(
                                island.centerX() + (int) Math.round(Math.cos(a) * 1000),
                                island.centerZ() + (int) Math.round(Math.sin(a) * 1000));
                        min = Math.min(min, r);
                        max = Math.max(max, r);
                    }
                    total++;
                    if (max / min > 1.15) {
                        organic++;
                    }
                    assertTrue(min >= IslandOutline.MIN_FACTOR * island.radius() - 1e-6);
                    assertTrue(max <= island.radius() + 1e-6);
                }
            }
        }
        assertTrue(organic > total * 0.8, "poucas ilhas com contorno irregular: " + organic + "/" + total);
    }

    @Test
    void gridIsRotatedNotAxisAligned() {
        IslandSettings s = IslandSettings.DEFAULTS;
        int aligned = 0;
        for (long seed = 1; seed <= 20; seed++) {
            IslandGrid grid = new IslandGrid(seed, s);
            double[] origin = grid.cellCenterWorld(0, 0);
            double[] east = grid.cellCenterWorld(1, 0);
            double dx = east[0] - origin[0];
            double dz = east[1] - origin[1];
            // Se o eixo da grade coincidisse com x, dz seria 0.
            if (Math.abs(dz) < 0.02 * s.cellSize) {
                aligned++;
            }
            assertTrue(Math.abs(s.cellSize - Math.hypot(dx, dz)) < 1e-6, "rotação não preserva distância");
        }
        assertTrue(aligned <= 2, "grade alinhada aos eixos em " + aligned + " de 20 seeds");
    }

    @Test
    void worksAtVeryLargeCoordinates() {
        IslandGrid grid = new IslandGrid(77L, IslandSettings.DEFAULTS);
        int far = 29_999_000;
        Island island = grid.nearestIsland(far, -far);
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
}
