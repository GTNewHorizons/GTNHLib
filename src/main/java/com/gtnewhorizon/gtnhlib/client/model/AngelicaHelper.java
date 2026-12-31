package com.gtnewhorizon.gtnhlib.client.model;

import net.minecraft.client.renderer.Tessellator;

import com.gtnewhorizons.angelica.api.shaders.ShaderPacks;
import com.gtnewhorizons.angelica.rendering.BlockMaterialAttribute;
import com.gtnewhorizons.angelica.rendering.StateAwareTessellator;

class AngelicaHelper {

    static boolean isMeshing(Tessellator tesselator) {
        return tesselator instanceof StateAwareTessellator saTess && saTess.angelica$isCeleritasMeshing();
    }

    /// This method doesn't need to mess with [com.gtnewhorizons.angelica.api.ExtCeleritasRenderBlocks] because that
    /// only affects [net.minecraft.client.renderer.RenderBlocks] methods, which we don't use.
    static void initAngelicaLighting(Tessellator tesselator) {
        if (!(tesselator instanceof StateAwareTessellator saTess)) return;

        saTess.angelica$setAppliedAo(true);
    }

    static boolean isShaderPackInUse() {
        return ShaderPacks.isInUse();
    }

    static boolean isShadedByShaderPack() {
        return BlockMaterialAttribute.skipDirectionalShading();
    }

    static void quadAngelicaLighting(Tessellator tesselator, boolean ao, boolean noDirectionalShading) {
        if (!(tesselator instanceof StateAwareTessellator saTess)) return;

        saTess.angelica$setAppliedAo(ao);
        saTess.angelica$setNoDirectionalShading(noDirectionalShading);
    }

    static void resetAngelicaLighting(Tessellator tesselator) {
        if (!(tesselator instanceof StateAwareTessellator saTess)) return;

        saTess.angelica$setAppliedAo(false);
        saTess.angelica$setNoDirectionalShading(false);
    }
}
