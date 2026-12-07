package com.gtnewhorizon.gtnhlib.mixins.early;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraftforge.common.MinecraftForge;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.gtnewhorizon.gtnhlib.GTNHLib;
import com.gtnewhorizon.gtnhlib.client.event.WorldJoinEvent;
import com.gtnewhorizon.gtnhlib.client.event.WorldLeaveEvent;

@Mixin(Minecraft.class)
public class MixinMinecraft_WorldJoinLeaveEvents {

    @Shadow
    public WorldClient theWorld;

    @Inject(
            method = "loadWorld(Lnet/minecraft/client/multiplayer/WorldClient;Ljava/lang/String;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/multiplayer/PlayerControllerMP;flipPlayer(Lnet/minecraft/entity/player/EntityPlayer;)V",
                    shift = At.Shift.AFTER))
    private void gtnhlib$postWorldJoin(WorldClient worldClientIn, String loadingMessage, CallbackInfo ci) {
        try {
            MinecraftForge.EVENT_BUS.post(new WorldJoinEvent());
        } catch (Throwable t) {
            GTNHLib.LOG.error("Exception while posting WorldJoinEvent", t);
        }
    }

    @Inject(method = "loadWorld(Lnet/minecraft/client/multiplayer/WorldClient;Ljava/lang/String;)V", at = @At("HEAD"))
    private void gtnhlib$postWorldLeave(WorldClient worldClientIn, String loadingMessage, CallbackInfo ci) {
        if (worldClientIn != null || theWorld == null) return;
        try {
            MinecraftForge.EVENT_BUS.post(new WorldLeaveEvent());
        } catch (Throwable t) {
            GTNHLib.LOG.error("Exception while posting WorldLeaveEvent", t);
        }
    }
}
