package io.github.leoncesarino.islandsofcreate.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.leoncesarino.islandsofcreate.config.IslandSettings;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;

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
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState randomState,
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

    /**
     * Features vanilla do bioma (lagos, fontes, etc.) podem pôr água, lava ou
     * bedrock. Depois da decoração, troca esses blocos por ar. Só mexe nas seções
     * que têm fluido ou bedrock (checagem pela paleta, que é rápida), então em
     * geral não custa nada.
     */
    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structureManager) {
        super.applyBiomeDecoration(level, chunk, structureManager);
        removeFluidsAndBedrock(chunk);
    }

    private static void removeFluidsAndBedrock(ChunkAccess chunk) {
        LevelChunkSection[] sections = chunk.getSections();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int baseX = chunk.getPos().getMinBlockX();
        int baseZ = chunk.getPos().getMinBlockZ();
        BlockState air = Blocks.AIR.defaultBlockState();

        for (int i = 0; i < sections.length; i++) {
            LevelChunkSection section = sections[i];
            if (section.hasOnlyAir() || !section.maybeHas(IslandChunkGenerator::isFluidOrBedrock)) {
                continue;
            }
            int sectionY = chunk.getSectionYFromSectionIndex(i);
            int baseY = SectionPos.sectionToBlockCoord(sectionY);
            for (int lx = 0; lx < 16; lx++) {
                for (int ly = 0; ly < 16; ly++) {
                    for (int lz = 0; lz < 16; lz++) {
                        BlockState state = section.getBlockState(lx, ly, lz);
                        if (isFluidOrBedrock(state)) {
                            chunk.setBlockState(cursor.set(baseX + lx, baseY + ly, baseZ + lz), air, false);
                        }
                    }
                }
            }
        }
    }

    private static boolean isFluidOrBedrock(BlockState state) {
        return !state.getFluidState().isEmpty() || state.is(Blocks.BEDROCK);
    }

    /** Altura do heightmap: topo da ilha + 1, ou o fundo do mundo onde não há ilha. */
    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        IslandGrid grid = IslandGrids.forSampler(random.sampler());
        Island island = grid.islandAt(x, z);
        if (island == null) {
            return level.getMinBuildHeight();
        }
        return IslandShape.surfaceHeight(island, x, z, level.getMinBuildHeight());
    }

    /** Coluna de blocos para jigsaw e outras consultas de terreno: pedra dentro da ilha, ar fora. */
    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        int minY = level.getMinBuildHeight();
        int height = level.getHeight();
        BlockState[] column = new BlockState[height];
        Arrays.fill(column, Blocks.AIR.defaultBlockState());

        IslandGrid grid = IslandGrids.forSampler(random.sampler());
        Island island = grid.islandAt(x, z);
        if (island != null) {
            BlockState stone = Blocks.STONE.defaultBlockState();
            for (int y = minY; y < minY + height; y++) {
                if (IslandShape.isSolid(island, x, y, z)) {
                    column[y - minY] = stone;
                }
            }
        }
        return new NoiseColumn(minY, column);
    }

    /**
     * Altura de spawn: o topo da ilha inicial. Não sabemos aqui o relevo exato do
     * centro (depende da seed); o heightmap corrige a posição do jogador quando os
     * chunks carregam.
     */
    @Override
    public int getSpawnHeight(LevelHeightAccessor level) {
        return IslandSettings.SPAWN_TOP_Y + 1;
    }

    /** Sem carvers vanilla: as cavernas já vêm do {@link IslandShape}. */
    @Override
    public void applyCarvers(WorldGenRegion level, long seed, RandomState random, BiomeManager biomeManager,
                             StructureManager structureManager, ChunkAccess chunk, GenerationStep.Carving step) {
    }

    /**
     * Põe a camada de superfície (grama, neve ou areia) e a terra logo abaixo, nas
     * colunas de ilha. O resto do miolo continua pedra, e os minérios vêm das
     * features vanilla do bioma, que só trocam pedra.
     */
    @Override
    public void buildSurface(WorldGenRegion level, StructureManager structureManager, RandomState random,
                             ChunkAccess chunk) {
        IslandGrid grid = IslandGrids.forSampler(random.sampler());
        ChunkPos pos = chunk.getPos();
        int minX = pos.getMinBlockX();
        int minZ = pos.getMinBlockZ();
        int maxX = minX + 15;
        int maxZ = minZ + 15;

        List<Island> islands = grid.islandsNear(minX, minZ, maxX, maxZ);
        if (islands.isEmpty()) {
            return;
        }

        int worldMinY = chunk.getMinBuildHeight();
        int worldMaxY = chunk.getMaxBuildHeight() - 1;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                Island island = islandContaining(islands, x, z);
                if (island == null) {
                    continue;
                }
                int top = Math.min(IslandShape.topY(island, x, z), worldMaxY);
                if (!IslandShape.isSolid(island, x, top, z)) {
                    continue;
                }
                SurfaceMaterial material = materialAt(random, x, top, z);
                for (int depth = 0; depth < SurfaceMaterial.TOP_DEPTH; depth++) {
                    int y = top - depth;
                    if (y < worldMinY || !IslandShape.isSolid(island, x, y, z)) {
                        break;
                    }
                    BlockState state = depth == 0
                            ? topBlock(material)
                            : subBlock(material);
                    chunk.setBlockState(cursor.set(x, y, z), state, false);
                }
            }
        }
    }

    /** Material da superfície da coluna, pelo bioma de terra do clima naquele ponto. */
    private SurfaceMaterial materialAt(RandomState random, int x, int y, int z) {
        if (getBiomeSource() instanceof IslandBiomeSource source) {
            LandBiome biome = source.landBiomeAtQuart(random.sampler(), x >> 2, y >> 2, z >> 2);
            if (biome != null) {
                return SurfaceMaterial.forBiome(biome);
            }
        }
        return SurfaceMaterial.GRASS;
    }

    private static BlockState topBlock(SurfaceMaterial material) {
        return switch (material) {
            case GRASS -> Blocks.GRASS_BLOCK.defaultBlockState();
            case SNOW -> Blocks.SNOW_BLOCK.defaultBlockState();
            case SAND -> Blocks.SAND.defaultBlockState();
        };
    }

    private static BlockState subBlock(SurfaceMaterial material) {
        return switch (material) {
            case GRASS, SNOW -> Blocks.DIRT.defaultBlockState();
            case SAND -> Blocks.SAND.defaultBlockState();
        };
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
