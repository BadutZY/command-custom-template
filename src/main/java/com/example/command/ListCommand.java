package com.example.command;

import com.example.command.config.CommandConfig;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

import java.util.Map;

public class ListCommand {

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(
                CommandManager.literal("command_custom_list")
                        .executes(ctx -> {
                            ServerCommandSource source = ctx.getSource();
                            Map<String, String> mappings = CommandConfig.getCommandMappings();

                            if (mappings.isEmpty()) {
                                source.sendFeedback(() -> Text.literal(
                                        "§eCommand Custom §8| §7No custom commands configured yet."), false);
                                return 0;
                            }

                            source.sendFeedback(() -> Text.literal(
                                    "§e§l--- Command Custom List (" + mappings.size() + " entries) ---"), false);

                            mappings.entrySet().stream()
                                    .sorted(Map.Entry.comparingByKey())
                                    .forEach(entry -> {
                                        String line = "§a/" + entry.getKey()
                                                + "  §8→  §b/" + entry.getValue();
                                        source.sendFeedback(() -> Text.literal(line), false);
                                    });

                            source.sendFeedback(() -> Text.literal(
                                    "§e§l-----------------------------------------"), false);

                            return mappings.size();
                        })
        );
    }
}