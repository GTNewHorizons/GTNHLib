package com.gtnewhorizon.gtnhlib.test.block;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.gtnhlib.api.blockstate.ContextualProperty;
import com.gtnewhorizon.gtnhlib.api.blockstate.IBlockWithProperties;
import com.gtnewhorizon.gtnhlib.api.blockstate.PropertyDefinition;
import com.gtnewhorizon.gtnhlib.client.model.color.IBlockColor;
import com.gtnewhorizon.gtnhlib.util.DirectionUtil;

import cpw.mods.fml.common.registry.GameRegistry;

public class BlockTestTintMul extends Block implements IBlockColor, IBlockWithProperties {

    private static final ContextualProperty<ForgeDirection> FACING = ContextualProperty.ofEnum(
            "facing",
            ForgeDirection.NORTH,
            (access, x, y, z, state) -> access.getTileEntity(x, y, z) instanceof TileTestTintMul tile ? tile.getFacing()
                    : ForgeDirection.NORTH);

    public BlockTestTintMul() {
        super(Material.wood);
        setHardness(2f);
    }

    public static void register() {
        final var tintMulTestBlock = new BlockTestTintMul();
        tintMulTestBlock.setBlockName("model_test_tint_mul");
        GameRegistry.registerBlock(tintMulTestBlock, "model_test_tint_mul");
        GameRegistry.registerTileEntity(TileTestTintMul.class, "tile_test_tint_mul");
    }

    @Override
    public void defineProperties(PropertyDefinition.Builder properties) {
        properties.add(FACING);
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase player, ItemStack itemIn) {
        if (world.getTileEntity(x, y, z) instanceof TileTestTintMul tile) {
            tile.setFacing(DirectionUtil.yawToDirection(player.rotationYaw));
        }
    }

    @Override
    public boolean hasTileEntity(int meta) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, int meta) {
        return new TileTestTintMul();
    }

    @Override
    public int colorMultiplier(IBlockAccess world, int x, int y, int z, int tintIndex) {
        return switch (tintIndex) {
            case 0 -> 0xFF0000; // red
            case 1 -> 0x00FF00; // green
            case 2 -> 0x0000FF; // blue
            case 3 -> 0xFFFF00; // yellow
            case 4 -> 0xFF00FF; // purple
            case 5 -> 0x00FFFF; // cyan
            default -> 0xFFFFFF;// white
        };
    }

    @Override
    public int colorMultiplier(ItemStack stack, int tintIndex) {
        // Like block
        return colorMultiplier(null, 0, 0, 0, tintIndex);
    }
}
