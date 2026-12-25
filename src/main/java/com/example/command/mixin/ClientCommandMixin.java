package com.example.command.mixin;

import com.example.command.config.CommandConfig;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.Optional;

/**
 * This mixin intercepts commands typed by the player on the client side
 * and translates custom aliases back to the original command before sending to server.
 *
 * This allows singleplayer / integrated server usage where the server-side dispatcher
 * might not have the alias registered yet.
 */
@Mixin(ClientPlayNetworkHandler.class)
public abstract class ClientCommandMixin {

    @ModifyVariable(method = "runClickEventCommand", at = @At("HEAD"), argsOnly = true)
    private String commandCustom_redirectCommand(String command) {
        if (command == null) return null;
        // command here is without leading slash
        // check if the first word matches an alias
        String[] parts = command.split("\\s+", 2);
        String firstWord = parts[0];

        Optional<String> original = CommandConfig.getOriginalForAlias(firstWord);
        if (original.isPresent()) {
            String replacement = original.get();
            if (parts.length > 1) {
                replacement = replacement + " " + parts[1];
            }
            return replacement;
        }
        return command;
    }
}