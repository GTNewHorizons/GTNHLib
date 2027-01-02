package com.gtnewhorizon.gtnhlib.mixins.early;

import net.minecraft.command.CommandHandler;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.ServerCommandManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.gtnewhorizon.gtnhlib.CommonProxy;
import com.gtnewhorizon.gtnhlib.brigadier.BrigadierApi;

@Mixin(CommandHandler.class)
public class MixinCommandHandler {

    @Unique
    private boolean gtnhlib$isServerCommandManager() {
        // this is used to make sure that we only inject into the server command handler
        return (Object) this instanceof ServerCommandManager;
    }

    /**
     * Thermos and its forks strip the leading slash before calling this, and vanilla strips one more below. A command
     * whose name starts with a slash, such as {@code //wand}, arrives here as {@code /wand} and would be looked up as
     * {@code wand}, so the slash vanilla is about to strip is put back.
     */
    @ModifyVariable(method = "executeCommand", at = @At("HEAD"), argsOnly = true)
    private String gtnhlib$keepSlashOnThermos(String command) {
        if (!gtnhlib$isServerCommandManager() || !CommonProxy.isThermosServer()) return command;

        String trimmed = command.trim();
        if (!trimmed.startsWith("/")) return command;

        int space = trimmed.indexOf(' ');
        String name = space == -1 ? trimmed : trimmed.substring(0, space);
        if (BrigadierApi.getCommandDispatcher().getRoot().getChild(name) == null) return command;

        return "/" + trimmed;
    }

    /**
     * An empty console line or a lone slash is not a command, so do not report it as an unknown one.
     */
    @Inject(
            method = "executeCommand",
            at = @At(value = "NEW", target = "()Lnet/minecraft/command/CommandNotFoundException;"),
            cancellable = true)
    private void gtnhlib$ignoreEmptyCommand(ICommandSender sender, String command,
            CallbackInfoReturnable<Integer> cir) {
        if (gtnhlib$isServerCommandManager() && command.trim().isEmpty()) cir.setReturnValue(0);
    }

}
