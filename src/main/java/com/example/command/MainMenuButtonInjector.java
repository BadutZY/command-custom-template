package com.example.command;

import com.example.command.screen.CommandCustomScreen;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class MainMenuButtonInjector {

    public static void injectButton(Screen screen, MinecraftClient client) {
        int btnWidth  = 110;
        int btnHeight = 20;
        int btnX      = 10;
        // Raise the button higher: bottom-left, 58px from bottom edge
        int btnY      = screen.height - 58;

        ButtonWidget button = ButtonWidget.builder(
                Text.literal("§bCustom Command"),
                btn -> client.setScreen(new CommandCustomScreen(screen))
        ).dimensions(btnX, btnY, btnWidth, btnHeight).build();

        Screens.getButtons(screen).add(button);
    }
}