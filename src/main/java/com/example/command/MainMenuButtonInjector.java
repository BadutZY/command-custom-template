package com.example.command;

import com.example.command.screen.CommandCustomScreen;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class MainMenuButtonInjector {

    public static void injectButton(Screen screen, Minecraft client) {
        int btnWidth  = 110;
        int btnHeight = 20;
        int btnX      = 10;
        // Raise the button higher: bottom-left, 58px from bottom edge
        int btnY      = screen.height - 58;

        Button button = Button.builder(
                Component.literal("§bCustom Command"),
                btn -> client.setScreenAndShow(new CommandCustomScreen(screen))
        ).bounds(btnX, btnY, btnWidth, btnHeight).build();

        Screens.getWidgets(screen).add(button);
    }
}