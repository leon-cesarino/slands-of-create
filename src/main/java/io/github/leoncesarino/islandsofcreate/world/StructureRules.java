package io.github.leoncesarino.islandsofcreate.world;

/**
 * Regras puras de onde estruturas do vanilla podem nascer.
 * Não depende do Minecraft, então pode ser testada com JUnit.
 */
public final class StructureRules {

    /** Raio em blocos ao redor do centro da ilha onde uma vila pode nascer. */
    public static final int VILLAGE_SITE_RADIUS = 24;

    private StructureRules() {
    }

    /** Estruturas só podem começar em um ponto que esteja dentro de uma ilha. */
    public static boolean allowsStructureAt(IslandGrid grid, int x, int z) {
        return grid.islandAt(x, z) != null;
    }

    /** Vila só pode começar perto do centro de uma ilha marcada para ter vila. */
    public static boolean isVillageSite(IslandGrid grid, int x, int z) {
        Island island = grid.islandAt(x, z);
        if (island == null || !island.hasVillage()) {
            return false;
        }
        long dx = x - island.centerX();
        long dz = z - island.centerZ();
        return dx * dx + dz * dz <= (long) VILLAGE_SITE_RADIUS * VILLAGE_SITE_RADIUS;
    }
}
