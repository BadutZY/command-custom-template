package com.example.command.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class CommandConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("command-custom");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("command-custom.json");

    // key = original command (e.g. "gamemode creative"), value = custom alias (e.g. "creative")
    private static Map<String, String> commandMappings = new ConcurrentHashMap<>();

    public static Map<String, String> getCommandMappings() {
        return Collections.unmodifiableMap(commandMappings);
    }

    /**
     * Add or update a mapping. Returns false if the custom alias is already used by another original command.
     */
    public static boolean addMapping(String originalCommand, String customAlias) {
        String normalizedOriginal = normalizeCommand(originalCommand);
        String normalizedAlias = normalizeCommand(customAlias);

        // Check if the custom alias is already used by a DIFFERENT original command
        for (Map.Entry<String, String> entry : commandMappings.entrySet()) {
            if (entry.getValue().equalsIgnoreCase(normalizedAlias)
                    && !entry.getKey().equalsIgnoreCase(normalizedOriginal)) {
                return false; // alias conflict
            }
        }

        commandMappings.put(normalizedOriginal, normalizedAlias);
        save();
        return true;
    }

    public static void removeMapping(String originalCommand) {
        commandMappings.remove(normalizeCommand(originalCommand));
        save();
    }

    public static boolean hasAlias(String customAlias) {
        String normalized = normalizeCommand(customAlias);
        return commandMappings.values().stream().anyMatch(v -> v.equalsIgnoreCase(normalized));
    }

    /**
     * Given a custom alias, return the original command string (without leading slash).
     */
    public static Optional<String> getOriginalForAlias(String alias) {
        String normalized = normalizeCommand(alias);
        return commandMappings.entrySet().stream()
                .filter(e -> e.getValue().equalsIgnoreCase(normalized))
                .map(Map.Entry::getKey)
                .findFirst();
    }

    private static String normalizeCommand(String cmd) {
        if (cmd == null) return "";
        cmd = cmd.trim();
        if (cmd.startsWith("/")) cmd = cmd.substring(1);
        return cmd.trim();
    }

    public static void load() {
        if (!Files.exists(CONFIG_PATH)) {
            commandMappings = new ConcurrentHashMap<>();
            return;
        }
        try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
            Type type = new TypeToken<Map<String, String>>() {}.getType();
            Map<String, String> loaded = GSON.fromJson(reader, type);
            commandMappings = loaded != null ? new ConcurrentHashMap<>(loaded) : new ConcurrentHashMap<>();
            LOGGER.info("Loaded {} command mappings.", commandMappings.size());
        } catch (IOException e) {
            LOGGER.error("Failed to load command-custom config", e);
            commandMappings = new ConcurrentHashMap<>();
        }
    }

    public static void save() {
        try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
            GSON.toJson(commandMappings, writer);
        } catch (IOException e) {
            LOGGER.error("Failed to save command-custom config", e);
        }
    }
}