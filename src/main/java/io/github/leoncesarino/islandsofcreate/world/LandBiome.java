package io.github.leoncesarino.islandsofcreate.world;

import java.util.Locale;

/**
 * Tipos de bioma de terra das ilhas, escolhidos por temperatura e umidade.
 *
 * <p>Java puro. Cada tipo é um "slot": o biome source mapeia cada slot a um bioma
 * real pelo JSON do tipo de mundo (campo {@code land_biomes}), então um datapack
 * pode trocar qual bioma ocupa cada slot, inclusive por biomas de outros mods.
 *
 * <p>A tabela segue a dos biomas "do meio" do overworld vanilla (linhas =
 * temperatura, colunas = umidade), sem os biomas que dependem de relevo.
 */
public enum LandBiome {
    SNOWY_PLAINS,
    SNOWY_TAIGA,
    TAIGA,
    PLAINS,
    FOREST,
    FLOWER_FOREST,
    BIRCH_FOREST,
    DARK_FOREST,
    SAVANNA,
    JUNGLE,
    DESERT;

    /** Limites entre os 5 níveis de temperatura (os mesmos do vanilla). */
    private static final double[] TEMPERATURE_STEPS = {-0.45, -0.15, 0.2, 0.55};
    /** Limites entre os 5 níveis de umidade (os mesmos do vanilla). */
    private static final double[] HUMIDITY_STEPS = {-0.35, -0.1, 0.1, 0.3};

    private static final LandBiome[][] TABLE = {
            // umidade: seco ........................................ úmido
            {SNOWY_PLAINS, SNOWY_PLAINS, SNOWY_PLAINS, SNOWY_TAIGA, TAIGA},   // frio
            {PLAINS, PLAINS, FOREST, TAIGA, TAIGA},
            {FLOWER_FOREST, PLAINS, FOREST, BIRCH_FOREST, DARK_FOREST},
            {SAVANNA, SAVANNA, FOREST, JUNGLE, JUNGLE},
            {DESERT, DESERT, DESERT, DESERT, DESERT},                         // quente
    };

    /** Nome usado como chave no JSON, por exemplo {@code snowy_plains}. */
    public String slot() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Escolhe o tipo de bioma para os valores de temperatura e umidade (escala do vanilla, ~[-1, 1]). */
    public static LandBiome select(double temperature, double humidity) {
        return TABLE[level(temperature, TEMPERATURE_STEPS)][level(humidity, HUMIDITY_STEPS)];
    }

    private static int level(double value, double[] steps) {
        int level = 0;
        while (level < steps.length && value >= steps[level]) {
            level++;
        }
        return level;
    }
}
