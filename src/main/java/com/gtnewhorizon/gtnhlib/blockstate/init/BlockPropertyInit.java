package com.gtnewhorizon.gtnhlib.blockstate.init;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.IBlockAccess;

import org.jetbrains.annotations.Nullable;

import com.gtnewhorizon.gtnhlib.blockstate.core.BlockProperty;
import com.gtnewhorizon.gtnhlib.blockstate.core.BlockPropertyTrait;
import com.gtnewhorizon.gtnhlib.blockstate.core.MetaBlockProperty;
import com.gtnewhorizon.gtnhlib.blockstate.properties.IntegerBlockProperty;
import com.gtnewhorizon.gtnhlib.blockstate.registry.BlockPropertyFactory;
import com.gtnewhorizon.gtnhlib.blockstate.registry.BlockPropertyRegistry;

/** @deprecated Use the block properties of {@link com.gtnewhorizon.gtnhlib.api.blockstate}. */
@Deprecated
public class BlockPropertyInit {

    public static void init() {
        MetaProperty metaProperty = new MetaProperty();

        BlockPropertyRegistry.registerProperty(new BlockPropertyFactory<Integer>() {

            @Override
            public BlockProperty<Integer> getProperty(IBlockAccess world, int x, int y, int z, Block block, int meta,
                    @Nullable TileEntity tile) {
                return metaProperty;
            }

            @Override
            public BlockProperty<Integer> getProperty(ItemStack stack, Item item, int meta) {
                return metaProperty;
            }
        });

        VanillaBlockProperties.initVanilla();
        HorizontalConnectionProperty.register();
        FlowerPotProperties.register();
        DoublePlantProperty.register();
        DoorHingeProperty.register();
        StairsProperty.register();
        FenceGateProperty.register();
        FireProperty.register();
        RedstoneWireProperty.register();
        StemProperty.register();
    }

    private static class MetaProperty implements IntegerBlockProperty, MetaBlockProperty<Integer> {

        @Override
        public String getName() {
            return "meta";
        }

        @Override
        public boolean hasTrait(BlockPropertyTrait trait) {
            return switch (trait) {
                case SupportsWorld, SupportsStacks, OnlyNeedsMeta, WorldMutable, StackMutable -> true;
                default -> false;
            };
        }

        /**
         * The whole meta is only the baseline a state is placed with, see {@code BlockStateImpl#getPlacedMeta}. Writing
         * it here would overwrite the other meta properties, which are applied before it.
         */
        @Override
        public int getMeta(Integer value, int existing) {
            return existing;
        }

        @Override
        public Integer getValue(int meta) {
            return meta;
        }
    }
}
