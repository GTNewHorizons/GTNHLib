package com.gtnewhorizon.gtnhlib.test.block;

import static net.minecraftforge.common.util.ForgeDirection.EAST;
import static net.minecraftforge.common.util.ForgeDirection.NORTH;
import static net.minecraftforge.common.util.ForgeDirection.SOUTH;
import static net.minecraftforge.common.util.ForgeDirection.WEST;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.gtnhlib.api.blockstate.BlockStates;
import com.gtnewhorizon.gtnhlib.api.blockstate.IBlockWithProperties;
import com.gtnewhorizon.gtnhlib.api.blockstate.MetaProperty;
import com.gtnewhorizon.gtnhlib.api.blockstate.PropertyDefinition;
import com.gtnewhorizon.gtnhlib.util.DirectionUtil;

import cpw.mods.fml.common.registry.GameRegistry;

public class BlockRotationTest extends Block implements IBlockWithProperties {

    private static final MetaProperty<ForgeDirection> FACING = MetaProperty
            .ofEnum("facing", MetaProperty.bits(0, 2), null, null, NORTH, SOUTH, WEST, EAST);

    public BlockRotationTest() {
        super(Material.iron);
    }

    public static void register(BlockRotationTest testBlock, String name) {
        testBlock.setBlockName(name);
        GameRegistry.registerBlock(testBlock, name);
    }

    @Override
    public void defineProperties(PropertyDefinition.Builder properties) {
        properties.add(FACING);
        properties.addItemReader((stack, state) -> state.with(FACING, EAST));
    }

    // Just have all test blocks use yaw to test things. We can rotate different ways either way.
    @Override
    public void onBlockPlacedBy(World worldIn, int x, int y, int z, EntityLivingBase placer, ItemStack itemIn) {
        var dir = DirectionUtil.yawToDirection(placer.rotationYaw);
        BlockStates.setValue(worldIn, x, y, z, FACING, dir, 2);
    }
}
