package io.github.leoncesarino.islandsofcreate.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.EnumMap;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

/**
 * Biome source das ilhas: {@code the_void} fora das ilhas e, dentro do círculo de
 * uma ilha, um bioma de terra escolhido pela temperatura e umidade do clima.
 *
 * <p>Como o vazio nunca está nas tags de bioma das estruturas, as estruturas
 * vanilla só conseguem começar sobre ilhas.
 *
 * <p>JSON (dentro de um {@code generator}):
 * <pre>
 * "biome_source": {
 *   "type": "islands_of_create:islands",
 *   "void_biome": "minecraft:the_void",
 *   "land_biomes": { "plains": "minecraft:plains", "forest": "minecraft:forest", ... }
 * }
 * </pre>
 * Os slots são os de {@link LandBiome}. Só {@code plains} é obrigatório; um slot
 * ausente usa o bioma de {@code plains}.
 */
public class IslandBiomeSource extends BiomeSource {
    public static final MapCodec<IslandBiomeSource> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Biome.CODEC.fieldOf("void_biome").forGetter(source -> source.voidBiome),
            Codec.unboundedMap(Codec.STRING, Biome.CODEC).fieldOf("land_biomes")
                    .forGetter(source -> source.configuredBiomes),
            Codec.DOUBLE.optionalFieldOf("biome_scale", 1.0).forGetter(source -> source.biomeScale)
    ).apply(instance, IslandBiomeSource::new));

    private final Holder<Biome> voidBiome;
    private final Map<String, Holder<Biome>> configuredBiomes;
    /** Escala dos biomas de terra: 1.0 é o normal, 4.0 deixa os biomas uns 4 vezes maiores. */
    private final double biomeScale;
    private final EnumMap<LandBiome, Holder<Biome>> landBiomes = new EnumMap<>(LandBiome.class);

    public IslandBiomeSource(Holder<Biome> voidBiome, Map<String, Holder<Biome>> configuredBiomes, double biomeScale) {
        if (!(biomeScale >= 1.0 && biomeScale <= 16.0)) {
            throw new IllegalArgumentException("biome_scale deve estar entre 1 e 16: " + biomeScale);
        }
        this.voidBiome = voidBiome;
        this.configuredBiomes = Map.copyOf(configuredBiomes);
        this.biomeScale = biomeScale;

        Holder<Biome> fallback = this.configuredBiomes.get(LandBiome.PLAINS.slot());
        if (fallback == null) {
            throw new IllegalArgumentException("land_biomes precisa ter ao menos o slot 'plains'");
        }
        for (LandBiome type : LandBiome.values()) {
            landBiomes.put(type, this.configuredBiomes.getOrDefault(type.slot(), fallback));
        }
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.concat(Stream.of(voidBiome), landBiomes.values().stream()).distinct();
    }

    @Override
    public Holder<Biome> getNoiseBiome(int quartX, int quartY, int quartZ, Climate.Sampler sampler) {
        LandBiome type = landBiomeAtQuart(sampler, quartX, quartY, quartZ);
        return type == null ? voidBiome : landBiomes.get(type);
    }

    /**
     * O tipo de bioma de terra na posição (em quarts, 1 quart = 4 blocos), ou
     * {@code null} se a posição estiver fora de qualquer ilha (vazio). O chunk
     * generator usa isto para escolher o material da superfície.
     */
    public LandBiome landBiomeAtQuart(Climate.Sampler sampler, int quartX, int quartY, int quartZ) {
        IslandGrid grid = IslandGrids.forSampler(sampler);
        // Centro do quart: x*4 + 2.
        if (grid.islandAt((quartX << 2) + 2, (quartZ << 2) + 2) == null) {
            return null;
        }
        // Amostra o clima em uma escala menor quando biome_scale > 1: os biomas ficam maiores.
        int sampleX = (int) Math.floor(quartX / biomeScale);
        int sampleZ = (int) Math.floor(quartZ / biomeScale);
        Climate.TargetPoint point = sampler.sample(sampleX, quartY, sampleZ);
        return LandBiome.select(
                Climate.unquantizeCoord(point.temperature()),
                Climate.unquantizeCoord(point.humidity()));
    }
}
