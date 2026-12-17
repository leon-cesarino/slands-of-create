package io.github.leoncesarino.islandsofcreate.registry;

import com.mojang.serialization.MapCodec;
import io.github.leoncesarino.islandsofcreate.IslandsOfCreate;
import io.github.leoncesarino.islandsofcreate.world.IslandChunkGenerator;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registro do gerador de chunks, usado nos JSON como {@code islands_of_create:islands}. */
public final class ModChunkGenerators {
    public static final DeferredRegister<MapCodec<? extends ChunkGenerator>> CHUNK_GENERATORS =
            DeferredRegister.create(Registries.CHUNK_GENERATOR, IslandsOfCreate.MOD_ID);

    public static final DeferredHolder<MapCodec<? extends ChunkGenerator>, MapCodec<IslandChunkGenerator>> ISLANDS =
            CHUNK_GENERATORS.register("islands", () -> IslandChunkGenerator.CODEC);

    private ModChunkGenerators() {
    }
}
