package com.example.command;

import com.example.command.config.CommandConfig;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CommandCustom implements ModInitializer {
    public static final String MOD_ID = "command-custom";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("Command Custom Mod initialized!");
        CommandConfig.load();

        // 26.4: Commands#getDispatcher() no longer exists, so the dispatcher is obtained
        // from Fabric's command registration callback instead.
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            CustomCommandManager.registerCustomCommands(dispatcher);
            ListCommand.register(dispatcher);
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            LOGGER.info("Command Custom: Server stopping, saving config.");
            CommandConfig.save();
        });
    }
}