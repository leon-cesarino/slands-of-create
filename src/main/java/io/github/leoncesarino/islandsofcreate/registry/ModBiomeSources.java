package io.github.leoncesarino.islandsofcreate.registry;

import com.mojang.serialization.MapCodec;
import io.github.leoncesarino.islandsofcreate.IslandsOfCreate;
import io.github.leoncesarino.islandsofcreate.world.IslandBiomeSource;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.BiomeSource;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registro do biome source, usado nos JSON como {@code islands_of_create:islands}. */
public final class ModBiomeSources {
    public static final DeferredRegister<MapCodec<? extends BiomeSource>> BIOME_SOURCES =
            DeferredRegister.create(Registries.BIOME_SOURCE, IslandsOfCreate.MOD_ID);

    public static final DeferredHolder<MapCodec<? extends BiomeSource>, MapCodec<IslandBiomeSource>> ISLANDS =
            BIOME_SOURCES.register("islands", () -> IslandBiomeSource.CODEC);

    private ModBiomeSources() {
    }
}
