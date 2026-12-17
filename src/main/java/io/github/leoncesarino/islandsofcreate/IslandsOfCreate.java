package io.github.leoncesarino.islandsofcreate;

import com.mojang.logging.LogUtils;
import io.github.leoncesarino.islandsofcreate.config.IslandsConfig;
import io.github.leoncesarino.islandsofcreate.registry.ModBiomeSources;
import io.github.leoncesarino.islandsofcreate.registry.ModChunkGenerators;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

/**
 * Ponto de entrada do mod.
 *
 * <p>O registro do chunk generator entra na Parte 5.
 */
@Mod(IslandsOfCreate.MOD_ID)
public class IslandsOfCreate {
    public static final String MOD_ID = "islands_of_create";
    public static final Logger LOGGER = LogUtils.getLogger();

    public IslandsOfCreate(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.COMMON, IslandsConfig.SPEC);
        modEventBus.addListener(IslandsConfig::onLoading);
        modEventBus.addListener(IslandsConfig::onReloading);
        ModBiomeSources.BIOME_SOURCES.register(modEventBus);
        ModChunkGenerators.CHUNK_GENERATORS.register(modEventBus);
        LOGGER.info("Islands of Create carregado");
    }
}
