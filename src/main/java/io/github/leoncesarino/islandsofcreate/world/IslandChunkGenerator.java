package io.github.leoncesarino.islandsofcreate.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;

/**
 * Gerador de chunks das ilhas.
 *
 * <p>Estende {@link NoiseBasedChunkGenerator} de propósito: o servidor só monta os
 * ruídos de clima (que alimentam o {@link IslandBiomeSource} e a seed da grade)
 * para esse tipo de gerador. O terreno, porém, não vem dos ruídos: vem de
 * {@link IslandShape}, a partir da {@link IslandGrid}.
 *
 * <p>Esta etapa (2 de 5) só faz o preenchimento de pedra e desliga os carvers
 * vanilla. A superfície (grama, terra, minérios), a vida no vazio e as alturas
 * para estruturas chegam nas etapas 3 e 4. Até lá, {@link #buildSurface} não faz nada.
 */
public class IslandChunkGenerator extends NoiseBasedChunkGenerator {
    public static final MapCodec<IslandChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(ChunkGenerator::getBiomeSource),
            NoiseGeneratorSettings.CODEC.fieldOf("settings").forGetter(IslandChunkGenerator::generatorSettings)
    ).apply(instance, IslandChunkGenerator::new));

    public IslandChunkGenerator(BiomeSource biomeSource, Holder<NoiseGeneratorSettings> settings) {
        super(biomeSource, settings);
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Executor executor, Blender blender, RandomState randomState,
                                                        StructureManager structureManager, ChunkAccess chunk) {
        IslandGrid grid = IslandGrids.forSampler(randomState.sampler());
        ChunkPos pos = chunk.getPos();
        int minX = pos.getMinBlockX();
        int minZ = pos.getMinBlockZ();
        int maxX = minX + 15;
        int maxZ = minZ + 15;

        List<Island> islands = grid.islandsNear(minX, minZ, maxX, maxZ);
        if (islands.isEmpty()) {
            return CompletableFuture.completedFuture(chunk);
        }

        int worldMinY = chunk.getMinBuildHeight();
        int worldMaxY = chunk.getMaxBuildHeight() - 1;
        BlockState stone = Blocks.STONE.defaultBlockState();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        // Só percorre as colunas que estão dentro de alguma ilha; o resto do chunk fica vazio.
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                Island island = islandContaining(islands, x, z);
                if (island == null) {
                    continue;
                }
                int bottom = Math.max(IslandShape.bottomY(island, x, z), worldMinY);
                int top = Math.min(IslandShape.topY(island, x, z), worldMaxY);
                for (int y = bottom; y <= top; y++) {
                    if (IslandShape.isSolid(island, x, y, z)) {
                        chunk.setBlockState(cursor.set(x, y, z), stone, false);
                    }
                }
            }
        }
        return CompletableFuture.completedFuture(chunk);
    }

    /** Sem carvers vanilla: as cavernas já vêm do {@link IslandShape}. */
    @Override
    public void applyCarvers(WorldGenRegion level, long seed, RandomState random, BiomeManager biomeManager,
                             StructureManager structureManager, ChunkAccess chunk, GenerationStep.Carving step) {
    }

    /** Superfície vazia nesta etapa (a etapa 3 põe grama e terra). */
    @Override
    public void buildSurface(WorldGenRegion level, StructureManager structureManager, RandomState random,
                             ChunkAccess chunk) {
    }

    private static Island islandContaining(List<Island> islands, int x, int z) {
        for (Island island : islands) {
            if (island.contains(x, z)) {
                return island;
            }
        }
        return null;
    }
}
