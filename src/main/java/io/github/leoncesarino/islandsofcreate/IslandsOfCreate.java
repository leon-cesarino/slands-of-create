package io.github.leoncesarino.islandsofcreate;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

/**
 * Ponto de entrada do mod.
 *
 * <p>Nesta etapa (Parte 1) o mod só carrega. Os registros do chunk generator e
 * do biome source entram nas Partes 4 e 5, e a configuração na Parte 2.
 */
@Mod(IslandsOfCreate.MOD_ID)
public class IslandsOfCreate {
    public static final String MOD_ID = "islands_of_create";
    public static final Logger LOGGER = LogUtils.getLogger();

    public IslandsOfCreate(IEventBus modEventBus, ModContainer modContainer) {
        LOGGER.info("Islands of Create carregado");
    }
}
