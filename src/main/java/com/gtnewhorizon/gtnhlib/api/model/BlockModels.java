package com.gtnewhorizon.gtnhlib.api.model;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.item.Item;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;

import com.gtnewhorizon.gtnhlib.client.model.ModelISBRH;
import com.gtnewhorizon.gtnhlib.client.model.color.BlockColor;
import com.gtnewhorizon.gtnhlib.client.model.color.IBlockColor;
import com.gtnewhorizon.gtnhlib.client.model.loading.ModelRegistry;
import com.gtnewhorizon.gtnhlib.client.model.loading.ResourceLoc.ModelLoc;

/// Registers and renders JSON block models. Call these methods only on the client.
public final class BlockModels {

    private BlockModels() {}

    /// Registers a mod whose jar has blockstate JSONs. GTNHLib skips the blockstate JSONs and the model textures of an
    /// unregistered mod. Call this before postInit.
    public static void registerModid(String modid) {
        ModelRegistry.registerModid(modid);
    }

    /// Registers `handler` for `blocks`. `handler` replaces the [IBlockColor] that a block implements.
    public static void registerBlockColors(IBlockColor handler, Block... blocks) {
        BlockColor.registerBlockColors(handler, blocks);
    }

    /// Gives `item` the model with the ID `model`, such as `mymod:item/wand` for `assets/mymod/models/item/wand.json`.
    /// Also call [#registerModid] before postInit. Otherwise, the model's textures aren't loaded.
    public static void registerItemModel(Item item, String model) {
        ModelRegistry.registerItemModel(item, ModelLoc.fromStr(model));
    }

    /// Returns the render type of JSON models, for [Block#getRenderType()]. A block with a blockstate JSON doesn't need
    /// this render type.
    public static int getModelRenderType() {
        return ModelISBRH.JSON_ISBRH_ID;
    }

    /// Renders the model of `block` at a position, even when the world has another block there.
    public static boolean renderBlockModel(IBlockAccess world, int x, int y, int z, Block block,
            RenderBlocks renderer) {
        return ModelISBRH.INSTANCE.get().renderWorldBlock(world, x, y, z, block, getModelRenderType(), renderer);
    }

    public static IIcon getParticleIcon(IBlockAccess world, int x, int y, int z) {
        return ModelISBRH.INSTANCE.get().getParticleIcon(world, x, y, z);
    }
}
