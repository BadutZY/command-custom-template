package com.example.command;

import java.util.Arrays;
import java.util.List;

public class MinecraftCommands {

    /**
     * A curated list of all major Minecraft 1.21.4 commands (without leading slash).
     * Used for suggestion/autocomplete in the config screen.
     */
    public static final List<String> ALL_COMMANDS = Arrays.asList(
            // Basic
            "help", "list", "say", "me", "msg", "tell", "teammsg", "tm", "w",
            // World / admin
            "gamemode creative", "gamemode survival", "gamemode adventure", "gamemode spectator",
            "gamemode 0", "gamemode 1", "gamemode 2", "gamemode 3",
            "difficulty peaceful", "difficulty easy", "difficulty normal", "difficulty hard",
            "time set day", "time set night", "time set noon", "time set midnight",
            "time add", "time query daytime", "time query gametime", "time query day",
            "weather clear", "weather rain", "weather thunder",
            "gamerule",
            "setworldspawn", "spawnpoint",
            "worldborder get", "worldborder set", "worldborder add", "worldborder center",
            "worldborder damage", "worldborder warning",
            // Player
            "tp", "teleport",
            "kill",
            "give",
            "summon",
            "effect give", "effect clear",
            "enchant",
            "xp add", "xp set", "xp query",
            "experience add", "experience set", "experience query",
            "attribute",
            "data get", "data merge", "data modify", "data remove",
            "item give", "item replace", "item modify",
            // Team / scoreboard
            "team add", "team remove", "team empty", "team join", "team leave",
            "team list", "team modify",
            "scoreboard objectives add", "scoreboard objectives remove", "scoreboard objectives list",
            "scoreboard objectives modify", "scoreboard objectives setdisplay",
            "scoreboard players get", "scoreboard players set", "scoreboard players add",
            "scoreboard players remove", "scoreboard players reset", "scoreboard players list",
            "scoreboard players operation", "scoreboard players enable",
            // Bossbar
            "bossbar add", "bossbar remove", "bossbar get", "bossbar set", "bossbar list",
            // Title / message
            "title", "subtitle", "actionbar",
            "tellraw",
            "playsound", "stopsound",
            "particle",
            // NBT / structure
            "setblock", "fill", "fillbiome", "clone",
            "place", "place feature", "place jigsaw", "place structure", "place template",
            "locate structure", "locate biome", "locate poi",
            "loot give", "loot spawn", "loot insert", "loot replace entity", "loot replace block",
            "function",
            "schedule function", "schedule clear",
            "execute",
            "return",
            "run",
            // Entity
            "ride", "spectate",
            "clear",
            // Server management
            "op", "deop",
            "ban", "ban-ip", "banlist",
            "pardon", "pardon-ip",
            "kick",
            "whitelist add", "whitelist remove", "whitelist list", "whitelist on", "whitelist off", "whitelist reload",
            "save-all", "save-off", "save-on",
            "stop", "restart",
            "reload",
            "perf", "debug",
            "publish",
            "seed",
            "defaultgamemode creative", "defaultgamemode survival", "defaultgamemode adventure", "defaultgamemode spectator",
            // Tags / advancement
            "tag add", "tag remove", "tag list",
            "advancement grant", "advancement revoke",
            "recipe give", "recipe take",
            // Misc
            "random", "return value",
            "tick", "tick freeze", "tick step", "tick unfreeze", "tick rate",
            "jfr", "perf start", "perf stop"
    );
}