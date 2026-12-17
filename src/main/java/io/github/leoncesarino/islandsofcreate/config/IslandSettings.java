package io.github.leoncesarino.islandsofcreate.config;

import io.github.leoncesarino.islandsofcreate.world.IslandOutline;
import java.util.ArrayList;
import java.util.List;

/**
 * Parâmetros de geração das ilhas, já validados.
 *
 * <p>Esta classe é Java puro (sem dependência do Minecraft) para poder ser
 * testada isoladamente. Ela também calcula o tamanho da célula e o jitter da
 * grade de ilhas, de forma que os limites de distância mínima e máxima entre
 * ilhas vizinhas sejam garantidos por construção.
 *
 * <h2>Matemática do espaçamento</h2>
 *
 * Cada célula da grade tem lado {@code C}. O centro da ilha de cada célula é
 * deslocado de {@code [-h, h]} em x e em z em relação ao centro da célula
 * (jitter). Para duas células vizinhas na ortogonal, a diferença dos
 * deslocamentos fica em {@code [-J, J]} com {@code J = 2h}. Então:
 *
 * <pre>
 *   dx in [C - J, C + J]     (eixo em que as células são vizinhas)
 *   dz in [-J, J]            (eixo perpendicular)
 *   distância entre centros d = sqrt(dx^2 + dz^2)
 *
 *   d_min = C - J                        (dz = 0, dx = C - J)
 *   d_max = sqrt((C + J)^2 + J^2)        (pior caso, nos cantos)
 * </pre>
 *
 * A distância borda a borda é {@code d - r1 - r2}. Com raios em
 * {@code [rMin, rMax]} e uma margem de segurança {@code m}:
 *
 * <pre>
 *   mínimo:  C - J - 2*rMax          >= minGap + m
 *   máximo:  d_max - 2*rMin          <= maxGap - m
 * </pre>
 *
 * Definindo {@code a = minGap + 2*rMax + m} e {@code b = maxGap + 2*rMin - m},
 * escolhe-se {@code C = a + J} (mínimo exato) e o maior {@code J} par tal que
 * {@code (a + 2J)^2 + J^2 <= b^2}. Existe solução se, e somente se, {@code b >= a}.
 *
 * <p>A margem {@code m} absorve o fato de que o contorno real de uma ilha pode
 * ficar um pouco abaixo ou acima do raio nominal; a forma de cada ilha nunca
 * pode ultrapassar o raio nominal horizontalmente.
 *
 * <p>Células vazias não existem: toda célula tem uma ilha. Isso é o que garante
 * o limite máximo para as quatro vizinhas ortogonais de cada ilha.
 */
public final class IslandSettings {
    /** Menor y do mundo. */
    public static final int WORLD_MIN_Y = -64;
    /** Limite superior (exclusivo, conservador) do mundo. */
    public static final int WORLD_MAX_Y = 320;
    /** Margem de segurança, em blocos, aplicada aos dois limites de distância. */
    public static final int SAFETY_MARGIN = 20;
    /** Altura do topo da ilha inicial (no centro). */
    public static final int SPAWN_TOP_Y = 20;
    /** Espessura da ilha inicial; maior que a de qualquer outra ilha. */
    public static final int SPAWN_THICKNESS = 55;
    /** Ilhas com raio menor que isto não recebem vila (não cabe uma vila inteira). */
    public static final int VILLAGE_MIN_RADIUS = 100;

    public static final IslandSettings DEFAULTS =
            create(650, 2000, 60, 200, 20, 45, -50, 20, 150, 8, 125, 0.5, 0L);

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

    /** Lado de cada célula da grade, em blocos. */
    public final int cellSize;
    /** Deslocamento máximo do centro da ilha em relação ao centro da célula, por eixo. */
    public final int jitterHalfRange;

    private IslandSettings(int minGap, int maxGap, int minRadius, int maxRadius,
                           int minThickness, int maxThickness,
                           int layerLow, int layerMid, int layerHigh, int layerVariation,
                           int spawnRadius, double villageFrequency, long seedOffset,
                           int cellSize, int jitterHalfRange) {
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
        this.cellSize = cellSize;
        this.jitterHalfRange = jitterHalfRange;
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

        int cellSize = 0;
        int jitter = 0;
        if (errors.isEmpty()) {
            int effectiveMin = (int) Math.floor(minRadius * IslandOutline.MIN_FACTOR);
            int[] layout = computeLayout(minGap, maxGap, effectiveMin, maxRadius);
            if (layout == null) {
                errors.add("impossível garantir as distâncias: com raios " + minRadius + ".." + maxRadius
                        + ", a distância máxima (" + maxGap + ") precisa ser pelo menos a mínima ("
                        + minGap + ") + 2*(raio máx - raio mín) + 2*" + SAFETY_MARGIN);
            } else {
                cellSize = layout[0];
                jitter = layout[1];
                String spawnError = checkSpawn(cellSize, jitter, minGap, maxGap,
                        effectiveMin, maxRadius, spawnRadius);
                if (spawnError != null) {
                    errors.add(spawnError);
                }
            }
        }

        if (!errors.isEmpty()) {
            throw new IllegalArgumentException(String.join("; ", errors));
        }
        return new IslandSettings(minGap, maxGap, minRadius, maxRadius, minThickness, maxThickness,
                layerLow, layerMid, layerHigh, layerVariation, spawnRadius, villageFrequency,
                seedOffset, cellSize, jitter);
    }

    /**
     * Calcula {@code {cellSize, jitterHalfRange}} ou {@code null} se não houver solução.
     * Ver a explicação no Javadoc da classe.
     */
    static int[] computeLayout(int minGap, int maxGap, int minRadius, int maxRadius) {
        long a = (long) minGap + 2L * maxRadius + SAFETY_MARGIN;
        long b = (long) maxGap + 2L * minRadius - SAFETY_MARGIN;
        if (b < a) {
            return null;
        }
        // Estimativa real de J: raiz positiva de 5J^2 + 4aJ + a^2 - b^2 = 0.
        double jEstimate = (-2.0 * a + Math.sqrt(5.0 * b * b - (double) a * a)) / 5.0;
        long h = (long) Math.floor(jEstimate / 2.0) + 1;
        while (h > 0 && !fitsMax(a, b, h)) {
            h--;
        }
        long cell = a + 2 * h;
        if (cell > Integer.MAX_VALUE / 4) {
            return null;
        }
        return new int[]{(int) cell, (int) h};
    }

    private static boolean fitsMax(long a, long b, long h) {
        long j = 2 * h;
        long x = a + 2 * j; // C + J com C = a + J
        return x * x + j * j <= b * b;
    }

    /**
     * A ilha inicial fica no centro da célula (0,0), sem jitter. Verifica que as
     * ilhas das células vizinhas respeitam os limites em relação a ela.
     */
    private static String checkSpawn(int cell, int h, int minGap, int maxGap,
                                     int minRadius, int maxRadius, int spawnRadius) {
        long minCenter = (long) cell - h;
        if (minCenter - spawnRadius - maxRadius < (long) minGap + SAFETY_MARGIN) {
            return "raio da ilha inicial (" + spawnRadius
                    + ") grande demais: ilhas vizinhas ficariam a menos de " + minGap
                    + " blocos dela";
        }
        long spawnEffective = (long) Math.floor(spawnRadius * IslandOutline.MIN_FACTOR);
        long t = (long) maxGap - SAFETY_MARGIN + spawnEffective + minRadius;
        long cx = (long) cell + h;
        if (cx * cx + (long) h * h > t * t) {
            return "raio da ilha inicial (" + spawnRadius
                    + ") pequeno demais: ilhas vizinhas ficariam a mais de " + maxGap
                    + " blocos dela";
        }
        return null;
    }

    @Override
    public String toString() {
        return "IslandSettings[gap=" + minGap + ".." + maxGap
                + ", radius=" + minRadius + ".." + maxRadius
                + ", thickness=" + minThickness + ".." + maxThickness
                + ", layers=" + layerLow + "/" + layerMid + "/" + layerHigh + "±" + layerVariation
                + ", spawnRadius=" + spawnRadius
                + ", villages=" + villageFrequency
                + ", seedOffset=" + seedOffset
                + ", cellSize=" + cellSize + ", jitter=±" + jitterHalfRange + "]";
    }
}
