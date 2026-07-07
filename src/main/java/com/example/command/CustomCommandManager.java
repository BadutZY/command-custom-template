package com.example.command;

import com.example.command.config.CommandConfig;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.ServerCommandSource;

import java.util.*;

import static net.minecraft.server.command.CommandManager.literal;

public class CustomCommandManager {

    /**
     * Register all custom aliases into the dispatcher.
     * Should be called after the server is started (so all vanilla commands are registered).
     */
    public static void registerCustomCommands(CommandDispatcher<ServerCommandSource> dispatcher, MinecraftServer server) {
        for (Map.Entry<String, String> entry : CommandConfig.getCommandMappings().entrySet()) {
            String original = entry.getKey(); // e.g. "gamemode creative"
            String alias = entry.getValue();  // e.g. "creative"
            registerAlias(dispatcher, original, alias);
        }
    }

    /**
     * Register a single alias. The alias, when executed (optionally with args), will run the original command string.
     */
    public static void registerAlias(CommandDispatcher<ServerCommandSource> dispatcher, String original, String alias) {
        // Split the alias to get the literal root + subcommands
        String[] aliasParts = alias.trim().split("\\s+");
        String aliasRoot = aliasParts[0];

        // Build a command that, when run, re-dispatches "original [remaining args]"
        var builder = literal(aliasRoot);

        // Allow extra arguments after the alias (for commands like /gamemode → /gm <mode>)
        builder.then(
                RequiredArgumentBuilder.<ServerCommandSource, String>argument("args", StringArgumentType.greedyString())
                        .executes(ctx -> {
                            String extraArgs = StringArgumentType.getString(ctx, "args");
                            String fullCommand = original + " " + extraArgs;
                            return executeOriginal(ctx.getSource(), dispatcher, fullCommand);
                        })
        ).executes(ctx -> executeOriginal(ctx.getSource(), dispatcher, original));

        try {
            dispatcher.register(builder);
            CommandCustom.LOGGER.info("Registered alias /{} → /{}", alias, original);
        } catch (Exception e) {
            CommandCustom.LOGGER.warn("Failed to register alias /{} → /{}: {}", alias, original, e.getMessage());
        }
    }

    private static int executeOriginal(ServerCommandSource source, CommandDispatcher<ServerCommandSource> dispatcher, String command) {
        try {
            ParseResults<ServerCommandSource> parsed = dispatcher.parse(command, source);
            return dispatcher.execute(parsed);
        } catch (Exception e) {
            source.sendError(net.minecraft.text.Text.literal("§cError running command: " + e.getMessage()));
            return 0;
        }
    }
}