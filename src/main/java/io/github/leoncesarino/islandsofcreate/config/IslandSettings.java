package io.github.leoncesarino.islandsofcreate.config;

import java.util.ArrayList;
import java.util.List;

/**
 * Parâmetros de geração das ilhas, já validados. Java puro (sem Minecraft), para
 * poder ser testado isoladamente.
 *
 * <h2>Espaçamento</h2>
 *
 * A distância <b>mínima</b> entre bordas é garantida: duas ilhas nunca ficam a menos
 * de {@code minGap + SAFETY_MARGIN} blocos de borda a borda (ver
 * {@code IslandGrid}). A distância <b>máxima</b> ({@code maxGap}) não é mais
 * garantida: as ilhas são distribuídas de forma irregular, e pode haver vazios
 * maiores. {@code maxGap} define a densidade média: quanto maior, menos ilhas.
 */
public final class IslandSettings {
    /** Menor y do mundo. */
    public static final int WORLD_MIN_Y = -64;
    /** Limite superior (exclusivo) do mundo. */
    public static final int WORLD_MAX_Y = 320;
    /** Margem de segurança, em blocos, somada à distância mínima. */
    public static final int SAFETY_MARGIN = 20;
    /** Altura do topo da ilha inicial (no centro). */
    public static final int SPAWN_TOP_Y = 20;
    /** Espessura da ilha inicial; maior que a de qualquer outra ilha. */
    public static final int SPAWN_THICKNESS = 55;
    /** Ilhas com raio menor que isto não recebem vila. */
    public static final int VILLAGE_MIN_RADIUS = 100;

    public static final IslandSettings DEFAULTS =
            create(350, 2000, 100, 300, 20, 45, -50, 20, 150, 8, 125, 0.5, 0L);

    public final int minGap;
    public final int maxGap;
    public final int minRadius;
    public final int maxRadius;
    public final int minThickness;
    public final int maxThickness;
    public final int layerLow;
    public final int layerMid;
    public final int layerHigh;
    public final int layerVariation;
    public final int spawnRadius;
    public final double villageFrequency;
    public final long seedOffset;

    private IslandSettings(int minGap, int maxGap, int minRadius, int maxRadius,
                           int minThickness, int maxThickness,
                           int layerLow, int layerMid, int layerHigh, int layerVariation,
                           int spawnRadius, double villageFrequency, long seedOffset) {
        this.minGap = minGap;
        this.maxGap = maxGap;
        this.minRadius = minRadius;
        this.maxRadius = maxRadius;
        this.minThickness = minThickness;
        this.maxThickness = maxThickness;
        this.layerLow = layerLow;
        this.layerMid = layerMid;
        this.layerHigh = layerHigh;
        this.layerVariation = layerVariation;
        this.spawnRadius = spawnRadius;
        this.villageFrequency = villageFrequency;
        this.seedOffset = seedOffset;
    }

    /**
     * Valida os parâmetros e cria as configurações.
     *
     * @throws IllegalArgumentException com todos os problemas encontrados
     */
    public static IslandSettings create(int minGap, int maxGap, int minRadius, int maxRadius,
                                        int minThickness, int maxThickness,
                                        int layerLow, int layerMid, int layerHigh, int layerVariation,
                                        int spawnRadius, double villageFrequency, long seedOffset) {
        List<String> errors = new ArrayList<>();

        if (minGap < 0) {
            errors.add("distância mínima entre ilhas não pode ser negativa");
        }
        if (minGap > maxGap) {
            errors.add("distância mínima entre ilhas (" + minGap
                    + ") maior que a máxima (" + maxGap + ")");
        }
        if (minRadius <= 0) {
            errors.add("raio mínimo das ilhas deve ser positivo");
        }
        if (minRadius > maxRadius) {
            errors.add("raio mínimo das ilhas (" + minRadius + ") maior que o máximo (" + maxRadius + ")");
        }
        if (minThickness <= 0) {
            errors.add("espessura mínima das ilhas deve ser positiva");
        }
        if (minThickness > maxThickness) {
            errors.add("espessura mínima das ilhas (" + minThickness
                    + ") maior que a máxima (" + maxThickness + ")");
        }
        if (spawnRadius <= 0) {
            errors.add("raio da ilha inicial deve ser positivo");
        }
        if (layerVariation < 0) {
            errors.add("variação de altura das camadas não pode ser negativa");
        }
        if (!(villageFrequency >= 0.0 && villageFrequency <= 1.0)) {
            errors.add("frequência das vilas deve estar entre 0 e 1");
        }
        int[] layers = {layerLow, layerMid, layerHigh};
        String[] layerNames = {"baixa", "média", "alta"};
        for (int i = 0; i < layers.length; i++) {
            if (layers[i] < WORLD_MIN_Y || layers[i] >= WORLD_MAX_Y) {
                errors.add("altura da camada " + layerNames[i] + " (" + layers[i]
                        + ") fora do mundo [" + WORLD_MIN_Y + ", " + WORLD_MAX_Y + ")");
            } else if (layers[i] + layerVariation + maxThickness > WORLD_MAX_Y) {
                errors.add("camada " + layerNames[i] + ": altura + variação + espessura máxima passa de "
                        + WORLD_MAX_Y);
            }
        }

        if (!errors.isEmpty()) {
            throw new IllegalArgumentException(String.join("; ", errors));
        }
        return new IslandSettings(minGap, maxGap, minRadius, maxRadius, minThickness, maxThickness,
                layerLow, layerMid, layerHigh, layerVariation, spawnRadius, villageFrequency, seedOffset);
    }

    @Override
    public String toString() {
        return "IslandSettings[gap=" + minGap + ".." + maxGap
                + ", radius=" + minRadius + ".." + maxRadius
                + ", thickness=" + minThickness + ".." + maxThickness
                + ", layers=" + layerLow + "/" + layerMid + "/" + layerHigh + "±" + layerVariation
                + ", spawnRadius=" + spawnRadius
                + ", villages=" + villageFrequency
                + ", seedOffset=" + seedOffset + "]";
    }
}
