package com.gtnewhorizon.gtnhlib.api.blockstate;

import static net.minecraftforge.common.util.ForgeDirection.DOWN;
import static net.minecraftforge.common.util.ForgeDirection.EAST;
import static net.minecraftforge.common.util.ForgeDirection.NORTH;
import static net.minecraftforge.common.util.ForgeDirection.SOUTH;
import static net.minecraftforge.common.util.ForgeDirection.UNKNOWN;
import static net.minecraftforge.common.util.ForgeDirection.UP;
import static net.minecraftforge.common.util.ForgeDirection.WEST;

import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.BlockDoublePlant;
import net.minecraft.block.BlockStem;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntityFlowerPot;
import net.minecraftforge.common.util.ForgeDirection;

import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.gtnhlib.api.blockstate.VanillaProperties.DoorHinge;
import com.gtnewhorizon.gtnhlib.api.blockstate.VanillaProperties.StairsShape;
import com.gtnewhorizon.gtnhlib.api.blockstate.VanillaProperties.WireConnection;

/** Places what {@link VanillaPropertyReaders} reads, such as the neighbors that a fence connects to. */
final class VanillaPropertyPlacers {

    private VanillaPropertyPlacers() {}

    private static final Map<ForgeDirection, ContextualProperty<Boolean>> CONNECTIONS = ImmutableMap.of(
            EAST,
            VanillaProperties.CONNECTED_EAST,
            NORTH,
            VanillaProperties.CONNECTED_NORTH,
            SOUTH,
            VanillaProperties.CONNECTED_SOUTH,
            WEST,
            VanillaProperties.CONNECTED_WEST);

    /** Fences, panes, and walls connect to a copy of the block. */
    static void placeConnections(BlockStateFakeWorld world, int x, int y, int z, ContextualState state) {
        CONNECTIONS.forEach((side, property) -> {
            if (state.get(property)) {
                placeCopy(world, x, y, z, side, state.getState());
            }
        });
    }

    /** A straight wall has a post when a block is above the wall. */
    static void placeAboveWall(BlockStateFakeWorld world, int x, int y, int z, ContextualState state) {
        if (state.get(VanillaProperties.WALL_POST)) {
            placeCopy(world, x, y, z, UP, state.getState());
        }
    }

    static void placeGateWalls(BlockStateFakeWorld world, int x, int y, int z, ContextualState state) {
        if (state.get(VanillaProperties.FENCE_GATE_IN_WALL)) {
            ForgeDirection side = VanillaProperties.PUMPKIN_FACING.read(state.getState().getMetadata()).getRotation(UP);
            placeBlock(world, x, y, z, side, Blocks.cobblestone_wall, 0);
            placeBlock(world, x, y, z, side.getOpposite(), Blocks.cobblestone_wall, 0);
        }
    }

    /** Sideways stairs in front make an outer corner, and sideways stairs at the back make an inner corner. */
    static void placeCornerStairs(BlockStateFakeWorld world, int x, int y, int z, ContextualState state) {
        StairsShape shape = state.get(VanillaProperties.STAIRS_SHAPE);
        if (shape == StairsShape.STRAIGHT) {
            return;
        }

        int metadata = state.getState().getMetadata();
        ForgeDirection facing = VanillaProperties.STAIRS_FACING.read(metadata);
        boolean isOuter = shape == StairsShape.OUTER_LEFT || shape == StairsShape.OUTER_RIGHT;
        ForgeDirection cornerSide = isOuter ? facing : facing.getOpposite();
        boolean isLeft = shape == StairsShape.OUTER_LEFT || shape == StairsShape.INNER_LEFT;
        ForgeDirection cornerFacing = facing.getRotation(isLeft ? DOWN : UP);
        int cornerMetadata = VanillaProperties.STAIRS_FACING.write(metadata, cornerFacing);
        placeBlock(world, x, y, z, cornerSide, state.getState().getBlock(), cornerMetadata);
    }

    private static final MetaProperty<ForgeDirection> LOWER_DOOR_FACING = MetaProperty
            .ofEnum("facing", 0b0011, WEST, NORTH, EAST, SOUTH);

    /** The metadata of the lower half has the facing and the open bit. The metadata of the upper half has the hinge. */
    static void placeOtherDoorHalf(BlockStateFakeWorld world, int x, int y, int z, ContextualState state) {
        final int UPPER_HALF = 0b1000;
        final int RIGHT_HINGE = 0b0001;
        Block block = state.getState().getBlock();
        boolean isUpperHalf = (state.getState().getMetadata() & UPPER_HALF) != 0;
        if (!isUpperHalf) {
            boolean isRight = state.get(VanillaProperties.DOOR_HINGE) == DoorHinge.RIGHT;
            placeBlock(world, x, y, z, UP, block, isRight ? UPPER_HALF | RIGHT_HINGE : UPPER_HALF);
            return;
        }

        int lowerMetadata = VanillaProperties.OPEN.write(0, state.get(VanillaProperties.DOOR_OPEN));
        ForgeDirection facing = state.get(VanillaProperties.DOOR_FACING);
        // the facing is `UNKNOWN` when the door didn't have a lower half
        if (facing != UNKNOWN) {
            lowerMetadata = LOWER_DOOR_FACING.write(lowerMetadata, facing);
        }
        placeBlock(world, x, y, z, DOWN, block, lowerMetadata);
    }

    static void placeLowerPlantHalf(BlockStateFakeWorld world, int x, int y, int z, ContextualState state) {
        if (BlockDoublePlant.func_149887_c(state.getState().getMetadata())) {
            int variant = state.get(VanillaProperties.DOUBLE_PLANT_VARIANT);
            placeBlock(world, x, y, z, DOWN, state.getState().getBlock(), variant);
        }
    }

    static void placePottedPlant(BlockStateFakeWorld world, int x, int y, int z, ContextualState state) {
        // null for an empty pot
        Item plant = (Item) Item.itemRegistry.getObject(state.get(VanillaProperties.FLOWER_POT_ITEM));
        TileEntityFlowerPot pot = new TileEntityFlowerPot();
        pot.func_145964_a(plant, state.get(VanillaProperties.FLOWER_POT_ITEM_METADATA));
        world.setTileEntity(x, y, z, pot);
    }

    static void placeFruit(BlockStateFakeWorld world, int x, int y, int z, ContextualState state) {
        ForgeDirection side = state.get(VanillaProperties.STEM_FACING);
        if (side != UP) {
            placeBlock(world, x, y, z, side, ((BlockStem) state.getState().getBlock()).field_149877_a, 0);
        }
    }

    private static final Map<ForgeDirection, ContextualProperty<Boolean>> FIRE_SIDES = ImmutableMap.of(
            EAST,
            VanillaProperties.FIRE_EAST,
            NORTH,
            VanillaProperties.FIRE_NORTH,
            SOUTH,
            VanillaProperties.FIRE_SOUTH,
            UP,
            VanillaProperties.FIRE_UP,
            WEST,
            VanillaProperties.FIRE_WEST);

    /** Planks burn. Fire without a burning side stands on stone. */
    static void placeBurningBlocks(BlockStateFakeWorld world, int x, int y, int z, ContextualState state) {
        FIRE_SIDES.forEach((side, property) -> {
            if (state.get(property)) {
                placeBlock(world, x, y, z, side, Blocks.planks, 0);
            }
        });
        boolean isStanding = FIRE_SIDES.values().stream().noneMatch(state::get);
        if (isStanding) {
            placeBlock(world, x, y, z, DOWN, Blocks.stone, 0);
        }
    }

    private static final Map<ForgeDirection, ContextualProperty<WireConnection>> WIRES = ImmutableMap.of(
            EAST,
            VanillaProperties.WIRE_EAST,
            NORTH,
            VanillaProperties.WIRE_NORTH,
            SOUTH,
            VanillaProperties.WIRE_SOUTH,
            WEST,
            VanillaProperties.WIRE_WEST);

    static void placeWires(BlockStateFakeWorld world, int x, int y, int z, ContextualState state) {
        WIRES.forEach((side, property) -> {
            WireConnection connection = state.get(property);
            if (connection == WireConnection.SIDE) {
                placeBlock(world, x, y, z, side, Blocks.redstone_wire, 0);
            } else if (connection == WireConnection.UP) {
                placeBlock(world, x, y, z, side, Blocks.stone, 0);
                placeBlock(world, x, y + 1, z, side, Blocks.redstone_wire, 0);
            }
        });
    }

    private static void placeCopy(BlockStateFakeWorld world, int x, int y, int z, ForgeDirection side,
            BlockState state) {
        placeBlock(world, x, y, z, side, state.getBlock(), state.getMetadata());
    }

    private static void placeBlock(BlockStateFakeWorld world, int x, int y, int z, ForgeDirection side, Block block,
            int metadata) {
        world.setBlock(x + side.offsetX, y + side.offsetY, z + side.offsetZ, block, metadata, 0);
    }
}
