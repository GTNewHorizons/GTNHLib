package com.gtnewhorizon.gtnhlib.api.blockstate;

import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.IBlockAccess;

import com.gtnewhorizon.gtnhlib.GTNHLib;
import com.gtnewhorizon.gtnhlib.blockstate.core.BlockProperty;
import com.gtnewhorizon.gtnhlib.blockstate.registry.BlockPropertyRegistry;

/** Adds the properties registered for a block in {@link BlockPropertyRegistry} to the block's definition. */
final class OldPropertyRedirect {

    // the value name for a block or an item that the old property doesn't apply to
    private static final String NO_VALUE = "";

    private OldPropertyRedirect() {}

    static void addOldProperties(Block block, String blockName, PropertyDefinition.Builder builder) {
        final String VANILLA_PREFIX = "minecraft:";
        // `VanillaBlockProperties` registers the old properties of vanilla blocks. Redirect only the blocks of mods
        if (blockName.startsWith(VANILLA_PREFIX)) {
            return;
        }

        Map<String, BlockProperty<?>> itemProperties = BlockPropertyRegistry
                .getItemProperties(Item.getItemFromBlock(block));
        for (BlockProperty<?> oldProperty : BlockPropertyRegistry.getBlockProperties(block).values()) {
            String name = oldProperty.getName();
            if (builder.hasProperty(name)) {
                continue;
            }
            if (!ContextualProperty.isValidName(name)) {
                GTNHLib.LOG.warn("blockstate.redirect.skipped block={} property={}", blockName, name);
                continue;
            }
            ContextualProperty<String> property = ContextualProperty.ofUnlisted(
                    name,
                    value -> value,
                    NO_VALUE,
                    (access, x, y, z, state) -> readValueName(oldProperty, access, x, y, z));
            builder.add(property);

            BlockProperty<?> itemProperty = itemProperties.get(name);
            if (itemProperty != null) {
                builder.addItemReader((stack, state) -> state.with(property, readValueName(itemProperty, stack)));
            }
        }
    }

    private static <T> String readValueName(BlockProperty<T> property, IBlockAccess access, int x, int y, int z) {
        return property.appliesTo(access, x, y, z) ? property.stringify(property.getValue(access, x, y, z)) : NO_VALUE;
    }

    private static <T> String readValueName(BlockProperty<T> property, ItemStack stack) {
        return property.appliesTo(stack) ? property.stringify(property.getValue(stack)) : NO_VALUE;
    }
}
