package com.example.command;

import com.example.command.config.CommandConfig;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.gui.screen.TitleScreen;

public class CommandCustomClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        CommandConfig.load();

        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof TitleScreen) {
                MainMenuButtonInjector.injectButton(screen, client);
            }
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            CommandConfig.save();
        });
    }
}