package io.github.leoncesarino.islandsofcreate;

import com.mojang.logging.LogUtils;
import io.github.leoncesarino.islandsofcreate.config.IslandsConfig;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

/**
 * Ponto de entrada do mod.
 *
 * <p>Os registros do chunk generator e do biome source entram nas Partes 4 e 5.
 */
@Mod(IslandsOfCreate.MOD_ID)
public class IslandsOfCreate {
    public static final String MOD_ID = "islands_of_create";
    public static final Logger LOGGER = LogUtils.getLogger();

    public IslandsOfCreate(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.COMMON, IslandsConfig.SPEC);
        modEventBus.addListener(IslandsConfig::onLoading);
        modEventBus.addListener(IslandsConfig::onReloading);
        LOGGER.info("Islands of Create carregado");
    }
}
