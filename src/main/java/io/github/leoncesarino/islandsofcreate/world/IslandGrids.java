package io.github.leoncesarino.islandsofcreate.world;

import io.github.leoncesarino.islandsofcreate.config.IslandsConfig;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.level.biome.Climate;

/**
 * Entrega a {@link IslandGrid} de cada mundo para o biome source e (depois) para o
 * chunk generator, garantindo que os dois enxerguem exatamente as mesmas ilhas.
 *
 * <h2>Por que uma "impressão digital" do sampler?</h2>
 *
 * O {@code BiomeSource} só recebe um {@link Climate.Sampler}, nunca a seed do mundo.
 * Mas esse sampler vem de ruídos que dependem da seed. Então a "seed da grade" é um
 * hash dos valores de clima em alguns pontos fixos e distantes entre si. É
 * determinística (mesma seed, mesma impressão digital) e igual para quem receber o
 * mesmo sampler, que é o caso do biome source, do gerador e da geração de estruturas.
 *
 * <p>Isso só funciona se o gerador de chunks for um {@code NoiseBasedChunkGenerator}
 * (o servidor só monta ruídos de clima de verdade para ele). Ver o PLANO.md.
 */
public final class IslandGrids {
    /** Pontos de amostragem, em coordenadas de quart (1 quart = 4 blocos). */
    private static final int[][] PROBES = {
            {0, 0}, {1000, -731}, {-5000, 4093}, {12345, -9876},
            {-20011, -3333}, {777, 31000}, {-45000, 45000}, {33333, -27001},
    };
    private static final int MAX_CACHED_WORLDS = 8;

    private record Entry(Climate.Sampler sampler, IslandGrid grid) {
    }

    private static volatile Entry last;
    private static final ConcurrentHashMap<Long, IslandGrid> BY_FINGERPRINT = new ConcurrentHashMap<>();

    private IslandGrids() {
    }

    /** A grade do mundo ao qual o sampler pertence. Seguro para várias threads. */
    public static IslandGrid forSampler(Climate.Sampler sampler) {
        Entry entry = last;
        if (entry != null && entry.sampler == sampler) {
            return entry.grid;
        }
        long fingerprint = fingerprint(sampler);
        IslandGrid grid = BY_FINGERPRINT.get(fingerprint);
        if (grid == null) {
            if (BY_FINGERPRINT.size() >= MAX_CACHED_WORLDS) {
                BY_FINGERPRINT.clear();
            }
            grid = new IslandGrid(fingerprint, IslandsConfig.settings());
            BY_FINGERPRINT.put(fingerprint, grid);
        }
        last = new Entry(sampler, grid);
        return grid;
    }

    private static long fingerprint(Climate.Sampler sampler) {
        long hash = 0x4953_4C41_4E44_5321L;
        for (int[] probe : PROBES) {
            Climate.TargetPoint point = sampler.sample(probe[0], 0, probe[1]);
            hash = mix(hash ^ point.temperature());
            hash = mix(hash ^ point.humidity());
            hash = mix(hash ^ point.continentalness());
            hash = mix(hash ^ point.erosion());
            hash = mix(hash ^ point.weirdness());
        }
        return hash;
    }

    /** Finalizador do SplitMix64. */
    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
