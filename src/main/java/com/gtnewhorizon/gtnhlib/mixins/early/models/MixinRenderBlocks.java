package com.gtnewhorizon.gtnhlib.mixins.early.models;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.gtnewhorizon.gtnhlib.api.BlockModelInfo;
import com.gtnewhorizon.gtnhlib.client.model.ModelISBRH;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

@Mixin(RenderBlocks.class)
public abstract class MixinRenderBlocks {

    @ModifyExpressionValue(
            method = "renderBlockByRenderType",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/block/Block;getRenderType()I"))
    private int nhlib$useModelISBRH(int renderType, Block block) {
        return renderType != -1 && ((BlockModelInfo) block).nhlib$isModeled() ? ModelISBRH.JSON_ISBRH_ID : renderType;
    }
}
