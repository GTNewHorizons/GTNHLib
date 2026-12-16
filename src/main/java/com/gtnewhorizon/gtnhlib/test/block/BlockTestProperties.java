package com.gtnewhorizon.gtnhlib.test.block;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.World;

import com.gtnewhorizon.gtnhlib.api.blockstate.BlockState;
import com.gtnewhorizon.gtnhlib.api.blockstate.BlockStates;
import com.gtnewhorizon.gtnhlib.api.blockstate.IBlockWithProperties;
import com.gtnewhorizon.gtnhlib.api.blockstate.MetaProperty;
import com.gtnewhorizon.gtnhlib.api.blockstate.PropertyDefinition;
import com.gtnewhorizon.gtnhlib.api.blockstate.SavedProperty;

import cpw.mods.fml.common.registry.GameRegistry;

/// Has a {@link MetaProperty} and a {@link SavedProperty}. A click raises the saved fluid level, and a sneak click
/// toggles the running bit of the metadata. Each click prints the client's state before the change and the server's
/// state after the change.
public class BlockTestProperties extends Block implements IBlockWithProperties {

    private static final MetaProperty<Boolean> RUNNING = MetaProperty.ofBoolean("running", MetaProperty.bit(0));
    private static final SavedProperty<Integer> FLUID_LEVEL = SavedProperty.ofInteger("fluid_level", 0, 15, 0);

    public BlockTestProperties() {
        super(Material.rock);
        setHardness(0.5F);
        setBlockTextureName("gtnhlib:white");
    }

    public static void register() {
        final var testBlock = new BlockTestProperties();
        testBlock.setBlockName("properties_test");
        GameRegistry.registerBlock(testBlock, "properties_test");
    }

    @Override
    public void defineProperties(PropertyDefinition.Builder properties) {
        properties.add(RUNNING, FLUID_LEVEL);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
            float hitY, float hitZ) {
        final int NOTIFY_AND_SEND = 3;
        BlockState state = BlockStates.getState(world, x, y, z);
        if (world.isRemote) {
            player.addChatMessage(new ChatComponentTranslation("gtnhlib.test.properties.client", state.toString()));
            return true;
        }
        int levels = FLUID_LEVEL.getValues().size();
        BlockState changed = player.isSneaking() ? state.with(RUNNING, !state.get(RUNNING))
                : state.with(FLUID_LEVEL, (state.get(FLUID_LEVEL) + 1) % levels);
        BlockStates.setState(world, x, y, z, changed, NOTIFY_AND_SEND);
        player.addChatMessage(
                new ChatComponentTranslation(
                        "gtnhlib.test.properties.server",
                        BlockStates.getState(world, x, y, z).toString()));
        return true;
    }
}
