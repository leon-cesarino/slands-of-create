package io.github.leoncesarino.islandsofcreate.config;

import io.github.leoncesarino.islandsofcreate.IslandsOfCreate;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Configuração do mod (arquivo {@code config/islands_of_create-common.toml}).
 *
 * <p>Os valores são lidos uma única vez, quando o arquivo é carregado, e
 * convertidos em um {@link IslandSettings} imutável e validado. O gerador de
 * mundo usa sempre esse instantâneo, nunca o spec diretamente. Alterações no
 * arquivo com o jogo aberto só valem após reiniciar, para não mudar o terreno
 * no meio de um mundo já em geração.
 */
public final class IslandsConfig {
    public static final ModConfigSpec SPEC;

    private static final ModConfigSpec.IntValue MIN_GAP;
    private static final ModConfigSpec.IntValue MAX_GAP;
    private static final ModConfigSpec.IntValue MIN_RADIUS;
    private static final ModConfigSpec.IntValue MAX_RADIUS;
    private static final ModConfigSpec.IntValue MIN_THICKNESS;
    private static final ModConfigSpec.IntValue MAX_THICKNESS;
    private static final ModConfigSpec.IntValue LAYER_LOW;
    private static final ModConfigSpec.IntValue LAYER_MID;
    private static final ModConfigSpec.IntValue LAYER_HIGH;
    private static final ModConfigSpec.IntValue LAYER_VARIATION;
    private static final ModConfigSpec.IntValue SPAWN_RADIUS;
    private static final ModConfigSpec.DoubleValue VILLAGE_FREQUENCY;
    private static final ModConfigSpec.LongValue SEED_OFFSET;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.comment("Distância entre ilhas vizinhas, medida de borda a borda (em blocos).",
                        "O mod calcula a grade para garantir esses limites; combinações impossíveis",
                        "são recusadas e o mod volta aos valores padrão (veja o log).")
                .push("spacing");
        MIN_GAP = builder.comment("Distância mínima entre ilhas vizinhas.")
                .defineInRange("minDistance", 650, 0, 4000);
        MAX_GAP = builder.comment("Distância máxima entre ilhas vizinhas.")
                .defineInRange("maxDistance", 2000, 100, 8000);
        builder.pop();

        builder.comment("Tamanho das ilhas comuns (a ilha inicial é configurada à parte).")
                .push("islands");
        MIN_RADIUS = builder.comment("Raio mínimo, em blocos.")
                .defineInRange("minRadius", 60, 10, 500);
        MAX_RADIUS = builder.comment("Raio máximo, em blocos.")
                .defineInRange("maxRadius", 200, 10, 500);
        MIN_THICKNESS = builder.comment("Espessura mínima, em blocos.")
                .defineInRange("minThickness", 20, 5, 200);
        MAX_THICKNESS = builder.comment("Espessura máxima, em blocos.")
                .defineInRange("maxThickness", 45, 5, 200);
        builder.pop();

        builder.comment("Altura central de cada camada de ilhas (y). O mundo vai de -64 a 320.")
                .push("layers");
        LAYER_LOW = builder.comment("Camada baixa. Pode ser cortada no fundo do mundo.")
                .defineInRange("low", -50, -64, 319);
        LAYER_MID = builder.comment("Camada média.")
                .defineInRange("mid", 20, -64, 319);
        LAYER_HIGH = builder.comment("Camada alta.")
                .defineInRange("high", 150, -64, 319);
        LAYER_VARIATION = builder.comment("Variação aleatória de altura de cada ilha (± blocos).")
                .defineInRange("variation", 8, 0, 64);
        builder.pop();

        builder.comment("Ilha inicial: fica em (0,0), com topo em y=20 e é a mais espessa.")
                .push("spawnIsland");
        SPAWN_RADIUS = builder.comment("Raio da ilha inicial, em blocos.")
                .defineInRange("radius", 125, 20, 400);
        builder.pop();

        builder.comment("Estruturas.").push("structures");
        VILLAGE_FREQUENCY = builder.comment(
                        "Chance (0.0 a 1.0) de uma ilha com espaço suficiente ter uma vila no centro.")
                .defineInRange("villageFrequency", 0.5, 0.0, 1.0);
        builder.pop();

        builder.comment("Geração.").push("world");
        SEED_OFFSET = builder.comment(
                        "Somado à seed do mundo para variar a disposição das ilhas sem mudar a seed.")
                .defineInRange("seedOffset", 0L, Long.MIN_VALUE, Long.MAX_VALUE);
        builder.pop();

        SPEC = builder.build();
    }

    private static volatile IslandSettings snapshot = IslandSettings.DEFAULTS;

    private IslandsConfig() {
    }

    /** Configurações em uso pelo gerador de mundo (imutáveis e validadas). */
    public static IslandSettings settings() {
        return snapshot;
    }

    public static void onLoading(ModConfigEvent.Loading event) {
        if (event.getConfig().getSpec() != SPEC) {
            return;
        }
        try {
            snapshot = IslandSettings.create(
                    MIN_GAP.get(), MAX_GAP.get(),
                    MIN_RADIUS.get(), MAX_RADIUS.get(),
                    MIN_THICKNESS.get(), MAX_THICKNESS.get(),
                    LAYER_LOW.get(), LAYER_MID.get(), LAYER_HIGH.get(), LAYER_VARIATION.get(),
                    SPAWN_RADIUS.get(), VILLAGE_FREQUENCY.get(), SEED_OFFSET.get());
            IslandsOfCreate.LOGGER.info("Configuração carregada: {}", snapshot);
        } catch (IllegalArgumentException e) {
            snapshot = IslandSettings.DEFAULTS;
            IslandsOfCreate.LOGGER.error(
                    "Configuração inválida ({}). Usando os valores padrão: {}",
                    e.getMessage(), snapshot);
        }
    }

    public static void onReloading(ModConfigEvent.Reloading event) {
        if (event.getConfig().getSpec() != SPEC) {
            return;
        }
        IslandsOfCreate.LOGGER.warn(
                "A configuração de Islands of Create mudou com o jogo aberto. "
                        + "Reinicie o jogo para aplicar; o mundo em geração continua com os valores anteriores.");
    }
}
