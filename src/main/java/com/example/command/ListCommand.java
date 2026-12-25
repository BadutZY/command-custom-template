package com.example.command;

import com.example.command.config.CommandConfig;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

import java.util.Map;

public class ListCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("command_custom_list")
                        .executes(ctx -> {
                            CommandSourceStack source = ctx.getSource();
                            Map<String, String> mappings = CommandConfig.getCommandMappings();

                            if (mappings.isEmpty()) {
                                source.sendSuccess(() -> Component.literal(
                                        "§eCommand Custom §8| §7No custom commands configured yet."), false);
                                return 0;
                            }

                            source.sendSuccess(() -> Component.literal(
                                    "§e§l--- Command Custom List (" + mappings.size() + " entries) ---"), false);

                            mappings.entrySet().stream()
                                    .sorted(Map.Entry.comparingByKey())
                                    .forEach(entry -> {
                                        String line = "§a/" + entry.getKey()
                                                + "  §8→  §b/" + entry.getValue();
                                        source.sendSuccess(() -> Component.literal(line), false);
                                    });

                            source.sendSuccess(() -> Component.literal(
                                    "§e§l-----------------------------------------"), false);

                            return mappings.size();
                        })
        );
    }
}