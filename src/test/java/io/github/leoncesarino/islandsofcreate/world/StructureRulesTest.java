package io.github.leoncesarino.islandsofcreate.world;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.leoncesarino.islandsofcreate.config.IslandSettings;
import org.junit.jupiter.api.Test;

class StructureRulesTest {

    @Test
    void structuresOnlyStartInsideIslands() {
        IslandGrid grid = new IslandGrid(12345L, IslandSettings.DEFAULTS);
        assertTrue(StructureRules.allowsStructureAt(grid, 0, 0));
        int checked = 0;
        for (int x = -2000; x <= 2000; x += 97) {
            for (int z = -2000; z <= 2000; z += 97) {
                boolean inside = grid.islandAt(x, z) != null;
                assertTrue(StructureRules.allowsStructureAt(grid, x, z) == inside);
                if (!inside) {
                    checked++;
                }
            }
        }
        assertTrue(checked > 0, "deveria haver pontos de vazio para testar");
    }

    @Test
    void villagesOnlyNearCentersOfVillageIslands() {
        IslandSettings all = IslandSettings.create(350, 2000, 100, 300, 20, 45, -50, 20, 150, 8, 125, 1.0, 0L);
        IslandGrid grid = new IslandGrid(5L, all);
        int sites = 0;
        for (int cx = -10; cx <= 10; cx++) {
            for (int cz = -10; cz <= 10; cz++) {
                Island island = grid.islandInCell(cx, cz);
                if (island == null || !island.hasVillage()) {
                    continue;
                }
                assertTrue(StructureRules.isVillageSite(grid, island.centerX(), island.centerZ()));
                int edge = island.radius() / 2;
                assertFalse(StructureRules.isVillageSite(grid, island.centerX() + edge + 60, island.centerZ()));
                sites++;
            }
        }
        assertTrue(sites > 0, "deveria haver ilhas com vila");
    }

    @Test
    void noVillagesWhenFrequencyIsZero() {
        IslandSettings none = IslandSettings.create(350, 2000, 100, 300, 20, 45, -50, 20, 150, 8, 125, 0.0, 0L);
        IslandGrid grid = new IslandGrid(5L, none);
        for (int x = -1000; x <= 1000; x += 50) {
            for (int z = -1000; z <= 1000; z += 50) {
                assertFalse(StructureRules.isVillageSite(grid, x, z));
            }
        }
    }
}
