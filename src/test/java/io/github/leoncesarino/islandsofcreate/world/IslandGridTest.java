package io.github.leoncesarino.islandsofcreate.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.leoncesarino.islandsofcreate.config.IslandSettings;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class IslandGridTest {
    private static final long[] SEEDS = {0L, 1L, -1L, 12345L, 987654321987L, Long.MAX_VALUE, Long.MIN_VALUE};
    private static final int RANGE = 12;

    /** Espaço de borda a borda usando os raios máximos: o limite que a grade garante. */
    private static double edgeGap(Island a, Island b) {
        return Math.sqrt((double) a.distanceSqTo(b.centerX(), b.centerZ())) - a.radius() - b.radius();
    }

    private static List<Island> islandsIn(IslandGrid grid, int half) {
        List<Island> list = new ArrayList<>(grid.islandsNear(-half, -half, half, half));
        list.sort(Comparator.comparingInt(Island::cellX).thenComparingInt(Island::cellZ));
        return list;
    }

    /**
     * Valores fixos: se este teste quebrar, o algoritmo mudou e os mundos já gerados
     * ficariam com ilhas em outros lugares. Só atualize de propósito.
     */
    @Test
    void islandsMatchPinnedReferenceValues() {
        List<Island> list = islandsIn(new IslandGrid(12345L, IslandSettings.DEFAULTS), 3000);
        assertEquals(PINNED_A, list.get(0));
        assertEquals(PINNED_B, list.get(1));
    }

    private static final Island PINNED_A = new Island(-3, -4, -2524, -3162, 224, 31, 169, 138, 2, false, true,
            -1887030427929808710L);
    private static final Island PINNED_B = new Island(-3, -3, -2761, -2005, 291, 39, 43, 4, 1, false, false,
            -5460463197154633895L);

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

    @Test
    void differentSeedsAndOffsetsGiveDifferentIslands() {
        IslandSettings s = IslandSettings.DEFAULTS;
        IslandSettings shifted = IslandSettings.create(650, 2000, 60, 200, 20, 45, -50, 20, 150, 8, 125, 0.5, 1L);
        assertNotEquals(islandsIn(new IslandGrid(42L, s), 4000), islandsIn(new IslandGrid(43L, s), 4000));
        assertNotEquals(islandsIn(new IslandGrid(42L, s), 4000), islandsIn(new IslandGrid(42L, shifted), 4000));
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
                Island island = grid.islandInCell(x, z);
                assertEquals(x == 0 && z == 0, island != null && island.spawn());
            }
        }
    }

    @Test
    void islandPropertiesStayInsideConfiguredRanges() {
        IslandSettings s = IslandSettings.DEFAULTS;
        int[] layers = {s.layerLow, s.layerMid, s.layerHigh};

        for (long seed : SEEDS) {
            IslandGrid grid = new IslandGrid(seed, s);
            int cell = grid.cellSize();
            for (int x = -RANGE; x <= RANGE; x++) {
                for (int z = -RANGE; z <= RANGE; z++) {
                    Island island = grid.islandInCell(x, z);
                    if (island == null || island.spawn()) {
                        continue;
                    }
                    assertTrue(island.radius() >= s.minRadius && island.radius() <= s.maxRadius);
                    assertTrue(island.thickness() >= s.minThickness && island.thickness() <= s.maxThickness);
                    assertTrue(island.layer() >= 0 && island.layer() < 3);

                    int centerY = island.topY() - island.thickness() / 2;
                    assertTrue(Math.abs(centerY - layers[island.layer()]) <= s.layerVariation,
                            "altura central fora da camada: " + island);
                    assertEquals(island.topY() - island.thickness(), island.bottomY());
                    assertTrue(island.topY() < IslandSettings.WORLD_MAX_Y);

                    // O centro do candidato fica dentro da sua célula.
                    assertTrue(island.centerX() >= x * cell && island.centerX() <= (x + 1) * cell);
                    assertTrue(island.centerZ() >= z * cell && island.centerZ() <= (z + 1) * cell);
                }
            }
        }
    }

    @Test
    void allThreeLayersAreUsed() {
        IslandGrid grid = new IslandGrid(99L, IslandSettings.DEFAULTS);
        int[] counts = new int[3];
        int total = 0;
        for (Island island : islandsIn(grid, 9000)) {
            if (!island.spawn()) {
                counts[island.layer()]++;
                total++;
            }
        }
        assertTrue(total > 30, "poucas ilhas: " + total);
        for (int count : counts) {
            assertTrue(count > total / 6 && count < total / 2, "camadas desbalanceadas: "
                    + counts[0] + "/" + counts[1] + "/" + counts[2]);
        }
    }

    @Test
    void everyPairKeepsTheMinimumGap() {
        IslandSettings s = IslandSettings.DEFAULTS;
        for (long seed : new long[]{1L, 42L, 12345L}) {
            List<Island> all = islandsIn(new IslandGrid(seed, s), 6000);
            assertTrue(all.size() > 30);
            for (int i = 0; i < all.size(); i++) {
                for (int j = i + 1; j < all.size(); j++) {
                    double gap = edgeGap(all.get(i), all.get(j));
                    assertTrue(gap >= s.minGap, "ilhas a " + gap + " blocos (seed " + seed + "): "
                            + all.get(i) + " e " + all.get(j));
                }
            }
        }
    }

    @Test
    void islandsAreIrregularNotDiscsOrGrid() {
        int organic = 0;
        int total = 0;
        for (long seed : SEEDS) {
            IslandGrid grid = new IslandGrid(seed, IslandSettings.DEFAULTS);
            for (Island island : islandsIn(grid, 3000)) {
                if (island.spawn()) {
                    continue;
                }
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
        assertTrue(total > 50);
        assertTrue(organic > total * 0.8, "poucas ilhas com contorno irregular: " + organic + "/" + total);
    }

    @Test
    void nearestNeighborDistancesVary() {
        // Grade regular teria vizinhos quase todos à mesma distância. Aqui deve haver dispersão.
        IslandGrid grid = new IslandGrid(42L, IslandSettings.DEFAULTS);
        List<Island> all = islandsIn(grid, 6000);
        double min = Double.MAX_VALUE;
        double max = 0;
        for (Island p : all) {
            double best = Double.MAX_VALUE;
            for (Island q : all) {
                if (p != q) {
                    best = Math.min(best, Math.hypot(p.centerX() - q.centerX(), p.centerZ() - q.centerZ()));
                }
            }
            min = Math.min(min, best);
            max = Math.max(max, best);
        }
        assertTrue(max / min > 1.5, "vizinhos quase todos à mesma distância: " + min + ".." + max);
    }

    @Test
    void islandsNearMatchesBruteForce() {
        IslandGrid grid = new IslandGrid(555L, IslandSettings.DEFAULTS);
        Random rnd = new Random(1);
        int cell = grid.cellSize();
        int reach = IslandSettings.DEFAULTS.maxRadius + 2 * cell;

        for (int i = 0; i < 300; i++) {
            int minX = rnd.nextInt(30000) - 15000;
            int minZ = rnd.nextInt(30000) - 15000;
            int maxX = minX + rnd.nextInt(64);
            int maxZ = minZ + rnd.nextInt(64);

            List<Island> expected = new ArrayList<>();
            for (int cx = Math.floorDiv(minX - reach, cell); cx <= Math.floorDiv(maxX + reach, cell); cx++) {
                for (int cz = Math.floorDiv(minZ - reach, cell); cz <= Math.floorDiv(maxZ + reach, cell); cz++) {
                    Island island = grid.islandInCell(cx, cz);
                    if (island != null && island.intersectsBox(minX, minZ, maxX, maxZ)) {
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
                for (Island island : grid.islandsNear(x, z, x, z)) {
                    assertFalse(island.contains(x, z), "ilha ignorada em " + x + "," + z);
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
    void worksAtVeryLargeCoordinates() {
        IslandGrid grid = new IslandGrid(77L, IslandSettings.DEFAULTS);
        int far = 29_999_000;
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
        IslandSettings none = IslandSettings.create(350, 2000, 100, 300, 20, 45, -50, 20, 150, 8, 125, 0.0, 0L);
        IslandSettings all = IslandSettings.create(350, 2000, 100, 300, 20, 45, -50, 20, 150, 8, 125, 1.0, 0L);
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
                Island every = allGrid.islandInCell(x, z);
                Island some = halfGrid.islandInCell(x, z);
                Island noVillage = noneGrid.islandInCell(x, z);
                if (every == null) {
                    assertNull(some);
                    continue;
                }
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
        assertTrue(eligible > 20, "amostra pequena demais: " + eligible);
        double ratio = (double) withVillage / eligible;
        assertTrue(ratio > 0.3 && ratio < 0.7, "proporção de vilas com frequência 0,5: " + ratio);
    }
}
