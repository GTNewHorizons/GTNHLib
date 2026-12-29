package com.gtnewhorizon.gtnhlib.api.blockstate;

import static net.minecraftforge.common.util.ForgeDirection.DOWN;
import static net.minecraftforge.common.util.ForgeDirection.EAST;
import static net.minecraftforge.common.util.ForgeDirection.NORTH;
import static net.minecraftforge.common.util.ForgeDirection.SOUTH;
import static net.minecraftforge.common.util.ForgeDirection.UNKNOWN;
import static net.minecraftforge.common.util.ForgeDirection.UP;
import static net.minecraftforge.common.util.ForgeDirection.WEST;

import net.minecraft.block.Block;
import net.minecraft.block.BlockDirectional;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockDoublePlant;
import net.minecraft.block.BlockFence;
import net.minecraft.block.BlockPane;
import net.minecraft.block.BlockRailBase;
import net.minecraft.block.BlockRedstoneWire;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.BlockStem;
import net.minecraft.block.BlockWall;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.tileentity.TileEntityFlowerPot;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.Nullable;

import com.gtnewhorizon.gtnhlib.api.blockstate.VanillaProperties.DoorHinge;
import com.gtnewhorizon.gtnhlib.api.blockstate.VanillaProperties.RailMode;
import com.gtnewhorizon.gtnhlib.api.blockstate.VanillaProperties.SlabType;
import com.gtnewhorizon.gtnhlib.api.blockstate.VanillaProperties.StairsShape;
import com.gtnewhorizon.gtnhlib.api.blockstate.VanillaProperties.WireConnection;
import com.gtnewhorizon.gtnhlib.blockstate.mixin.BlockSkullExt;
import com.gtnewhorizon.gtnhlib.geometry.Axis;

/**
 * Reads the values of each {@link ContextualProperty} in {@link VanillaProperties}. For a value that vanilla computes
 * only to draw the block, such as a fence connection, the reader does the same checks as vanilla's renderer.
 */
final class VanillaPropertyReaders {

    static final int DOUBLE_TALL_GRASS = 2;
    static final String NO_PLANT = "none";
    // signs and skulls
    private static final int ROTATION_STEPS = 16;

    private VanillaPropertyReaders() {}

    /** Returns the property of fences, panes and walls. */
    static ContextualProperty<Boolean> createConnection(ForgeDirection side) {
        return ContextualProperty.ofBoolean(
                BlockProperty.nameConstant(side),
                false,
                (access, x, y, z, state) -> isConnected(access, x, y, z, state.getBlock(), side));
    }

    static ContextualProperty<Boolean> createFireSide(ForgeDirection side) {
        return ContextualProperty.ofBoolean(
                BlockProperty.nameConstant(side),
                false,
                (access, x, y, z, state) -> isBurning(access, x, y, z, side));
    }

    /**
     * @param powerSide the number that vanilla's renderer passes to {@code isPowerProviderOrWire()} for {@code side}
     */
    static ContextualProperty<WireConnection> createWireConnection(ForgeDirection side, int powerSide) {
        return ContextualProperty.ofEnum(
                BlockProperty.nameConstant(side),
                WireConnection.NONE,
                (access, x, y, z, state) -> readWireConnection(access, x, y, z, side, powerSide));
    }

    private static boolean isConnected(IBlockAccess access, int x, int y, int z, Block block, ForgeDirection side) {
        int sideX = x + side.offsetX;
        int sideZ = z + side.offsetZ;
        if (block instanceof BlockFence fence) {
            return fence.canConnectFenceTo(access, sideX, y, sideZ);
        }
        if (block instanceof BlockPane pane) {
            return pane.canPaneConnectTo(access, sideX, y, sideZ, side);
        }
        return block instanceof BlockWall wall && wall.canConnectWallTo(access, sideX, y, sideZ);
    }

    /** Fire that stands on a solid or flammable block doesn't burn on its sides. */
    private static boolean isBurning(IBlockAccess access, int x, int y, int z, ForgeDirection side) {
        boolean isStanding = World.doesBlockHaveSolidTopSurface(access, x, y - 1, z)
                || Blocks.fire.canCatchFire(access, x, y - 1, z, UP);
        return !isStanding && Blocks.fire
                .canCatchFire(access, x + side.offsetX, y + side.offsetY, z + side.offsetZ, side.getOpposite());
    }

    private static WireConnection readWireConnection(IBlockAccess access, int x, int y, int z, ForgeDirection side,
            int powerSide) {
        final int ANY_SIDE = -1;
        int sideX = x + side.offsetX;
        int sideZ = z + side.offsetZ;
        boolean isSideNormal = isNormalCube(access.getBlock(sideX, y, sideZ));
        boolean canClimb = isSideNormal && !isNormalCube(access.getBlock(x, y + 1, z));
        if (canClimb && access.getBlock(sideX, y + 1, sideZ) == Blocks.redstone_wire) {
            return WireConnection.UP;
        }
        boolean isConnected = BlockRedstoneWire.isPowerProviderOrWire(access, sideX, y, sideZ, powerSide)
                || (!isSideNormal && BlockRedstoneWire.isPowerProviderOrWire(access, sideX, y - 1, sideZ, ANY_SIDE))
                || (canClimb && BlockRedstoneWire.isPowerProviderOrWire(access, sideX, y + 1, sideZ, ANY_SIDE));
        return isConnected ? WireConnection.SIDE : WireConnection.NONE;
    }

    // `Block.isBlockNormalCube()` exists only on the client
    private static boolean isNormalCube(Block block) {
        return block.getMaterial().blocksMovement() && block.renderAsNormalBlock();
    }

    static boolean hasWallPost(IBlockAccess access, int x, int y, int z, BlockState state) {
        Block block = state.getBlock();
        boolean east = isConnected(access, x, y, z, block, EAST);
        boolean north = isConnected(access, x, y, z, block, NORTH);
        boolean south = isConnected(access, x, y, z, block, SOUTH);
        boolean west = isConnected(access, x, y, z, block, WEST);
        boolean isStraight = east == west && north == south && east != north;
        return !isStraight || !access.isAirBlock(x, y + 1, z);
    }

    static boolean isGateInWall(IBlockAccess access, int x, int y, int z, BlockState state) {
        ForgeDirection side = (BlockDirectional.getDirection(state.getMetadata()) & 1) == 0 ? EAST : SOUTH;
        return access.getBlock(x - side.offsetX, y, z - side.offsetZ) == Blocks.cobblestone_wall
                && access.getBlock(x + side.offsetX, y, z + side.offsetZ) == Blocks.cobblestone_wall;
    }

    static final MetaProperty<ForgeDirection> LOWER_DOOR_FACING = MetaProperty
            .ofEnum("facing", 0b0011, WEST, NORTH, EAST, SOUTH);

    static ForgeDirection readDoorFacing(IBlockAccess access, int x, int y, int z, BlockState state) {
        Integer metadata = findLowerDoorMetadata(access, x, y, z, state);
        return metadata != null ? LOWER_DOOR_FACING.read(metadata) : UNKNOWN;
    }

    static boolean readDoorOpen(IBlockAccess access, int x, int y, int z, BlockState state) {
        Integer metadata = findLowerDoorMetadata(access, x, y, z, state);
        return metadata != null && (metadata & 0b0100) != 0;
    }

    /** Returns null for an upper half without a lower half. */
    @Nullable
    private static Integer findLowerDoorMetadata(IBlockAccess access, int x, int y, int z, BlockState state) {
        boolean isUpperHalf = (state.getMetadata() & 0b1000) != 0;
        if (!isUpperHalf) {
            return state.getMetadata();
        }
        return access.getBlock(x, y - 1, z) instanceof BlockDoor ? access.getBlockMetadata(x, y - 1, z) : null;
    }

    /** The upper half has the hinge. */
    static DoorHinge readDoorHinge(IBlockAccess access, int x, int y, int z, BlockState state) {
        int metadata = state.getMetadata();
        boolean isUpperHalf = (metadata & 0b1000) != 0;
        if (!isUpperHalf) {
            if (!(access.getBlock(x, y + 1, z) instanceof BlockDoor)) {
                return DoorHinge.LEFT;
            }
            metadata = access.getBlockMetadata(x, y + 1, z);
        }
        return (metadata & 0b0001) != 0 ? DoorHinge.RIGHT : DoorHinge.LEFT;
    }

    /** The lower half has the variant. */
    static int readDoublePlantVariant(IBlockAccess access, int x, int y, int z, BlockState state) {
        if (!BlockDoublePlant.func_149887_c(state.getMetadata())) {
            return state.getMetadata() & 0b0111;
        }
        int lowerMetadata = access.getBlockMetadata(x, y - 1, z);
        boolean hasLowerHalf = access.getBlock(x, y - 1, z) == state.getBlock()
                && !BlockDoublePlant.func_149887_c(lowerMetadata);
        return hasLowerHalf ? lowerMetadata & 0b0111 : DOUBLE_TALL_GRASS;
    }

    static String readFlowerPotItem(IBlockAccess access, int x, int y, int z, BlockState state) {
        // vanilla only draws plants that are blocks
        Item item = access.getTileEntity(x, y, z) instanceof TileEntityFlowerPot pot ? pot.getFlowerPotItem() : null;
        return item instanceof ItemBlock ? Item.itemRegistry.getNameForObject(item) : NO_PLANT;
    }

    /** @throws IllegalArgumentException if no item has the name {@code itemName} */
    static String parsePlantName(String itemName) {
        if (!itemName.equals(NO_PLANT) && !Item.itemRegistry.containsKey(itemName)) {
            throw new IllegalArgumentException(
                    "Potted plant '" + itemName + "' (expected a registered item such as minecraft:red_flower)");
        }
        return itemName;
    }

    static int readFlowerPotItemMetadata(IBlockAccess access, int x, int y, int z, BlockState state) {
        return access.getTileEntity(x, y, z) instanceof TileEntityFlowerPot pot ? pot.getFlowerPotData() : 0;
    }

    private static final ForgeDirection[] FRUIT_SIDES = { WEST, EAST, NORTH, SOUTH };

    // `BlockStem.getState()` does the same, and exists only on the client
    static ForgeDirection readStemFacing(IBlockAccess access, int x, int y, int z, BlockState state) {
        final int FULLY_GROWN = 7;
        if (state.getMetadata() < FULLY_GROWN) {
            return UP;
        }
        Block fruit = ((BlockStem) state.getBlock()).field_149877_a;
        for (ForgeDirection side : FRUIT_SIDES) {
            if (access.getBlock(x + side.offsetX, y, z + side.offsetZ) == fruit) {
                return side;
            }
        }
        return UP;
    }

    static ForgeDirection readLeverFacing(IBlockAccess access, int x, int y, int z, BlockState state) {
        return switch (state.getMetadata() & 0b0111) {
            case 1 -> WEST;
            case 2 -> EAST;
            case 3 -> NORTH;
            case 4 -> SOUTH;
            case 5, 6 -> DOWN;
            default -> UP;
        };
    }

    static Axis readLeverAxis(IBlockAccess access, int x, int y, int z, BlockState state) {
        return switch (state.getMetadata() & 0b0111) {
            case 0, 6 -> Axis.X;
            case 5, 7 -> Axis.Z;
            default -> Axis.UNKNOWN;
        };
    }

    static Axis readQuartzAxis(IBlockAccess access, int x, int y, int z, BlockState state) {
        return switch (state.getMetadata()) {
            case 2 -> Axis.Y;
            case 3 -> Axis.X;
            case 4 -> Axis.Z;
            default -> Axis.UNKNOWN;
        };
    }

    static SlabType readSlabType(IBlockAccess access, int x, int y, int z, BlockState state) {
        if (state.getBlock().isOpaqueCube()) {
            return SlabType.DOUBLE;
        }
        return (state.getMetadata() & 0b1000) != 0 ? SlabType.TOP : SlabType.BOTTOM;
    }

    static ForgeDirection readRailFacing(IBlockAccess access, int x, int y, int z, BlockState state) {
        return switch (readRailShape(state)) {
            case 1, 3, 9 -> WEST;
            case 2, 7 -> EAST;
            case 5, 8 -> SOUTH;
            default -> NORTH;
        };
    }

    static RailMode readRailMode(IBlockAccess access, int x, int y, int z, BlockState state) {
        int shape = readRailShape(state);
        return shape >= 6 ? RailMode.TURNED : shape >= 2 ? RailMode.ASCENDING : RailMode.NONE;
    }

    /** Returns 0 or 1 for a flat rail, 2 to 5 for an ascending rail, and 6 to 9 for a turn. */
    private static int readRailShape(BlockState state) {
        // bit 3 is `powered` for a rail that can't turn
        boolean canTurn = !((BlockRailBase) state.getBlock()).isPowered();
        return canTurn ? state.getMetadata() : state.getMetadata() & 0b0111;
    }

    /** Returns degrees. */
    static float readSignRotation(IBlockAccess access, int x, int y, int z, BlockState state) {
        return state.getMetadata() * 360F / ROTATION_STEPS;
    }

    static String readSignText(IBlockAccess access, int x, int y, int z, BlockState state) {
        return access.getTileEntity(x, y, z) instanceof TileEntitySign sign ? String.join("\n", sign.signText) : "";
    }

    static int readSkullRotation(IBlockAccess access, int x, int y, int z, BlockState state) {
        return access.getTileEntity(x, y, z) instanceof BlockSkullExt skull
                ? skull.gtnhlib$getRotation() * 360 / ROTATION_STEPS
                : 0;
    }

    // vanilla's renderer does the same checks, and looks for an outer corner first
    static StairsShape readStairsShape(IBlockAccess access, int x, int y, int z, BlockState state) {
        int metadata = state.getMetadata();
        ForgeDirection facing = VanillaProperties.STAIRS_FACING.read(metadata);
        ForgeDirection front = findSidewaysStairs(access, x, y, z, metadata, facing);
        if (front != null && canTurnStairs(access, x, y, z, metadata, front.getOpposite())) {
            return front == facing.getRotation(DOWN) ? StairsShape.OUTER_LEFT : StairsShape.OUTER_RIGHT;
        }
        ForgeDirection back = findSidewaysStairs(access, x, y, z, metadata, facing.getOpposite());
        if (back != null && canTurnStairs(access, x, y, z, metadata, back)) {
            return back == facing.getRotation(DOWN) ? StairsShape.INNER_LEFT : StairsShape.INNER_RIGHT;
        }
        return StairsShape.STRAIGHT;
    }

    /** Returns the facing of the stairs at {@code side}, or null unless they are in the same half and face sideways. */
    @Nullable
    private static ForgeDirection findSidewaysStairs(IBlockAccess access, int x, int y, int z, int metadata,
            ForgeDirection side) {
        int sideX = x + side.offsetX;
        int sideZ = z + side.offsetZ;
        if (!(access.getBlock(sideX, y, sideZ) instanceof BlockStairs)) {
            return null;
        }
        int sideMetadata = access.getBlockMetadata(sideX, y, sideZ);
        if (VanillaProperties.STAIRS_HALF.read(sideMetadata) != VanillaProperties.STAIRS_HALF.read(metadata)) {
            return null;
        }
        ForgeDirection sideFacing = VanillaProperties.STAIRS_FACING.read(sideMetadata);
        ForgeDirection facing = VanillaProperties.STAIRS_FACING.read(metadata);
        boolean isSideways = Axis.fromDirection(sideFacing) != Axis.fromDirection(facing);
        return isSideways ? sideFacing : null;
    }

    private static boolean canTurnStairs(IBlockAccess access, int x, int y, int z, int metadata, ForgeDirection side) {
        int sideX = x + side.offsetX;
        int sideZ = z + side.offsetZ;
        return !(access.getBlock(sideX, y, sideZ) instanceof BlockStairs)
                || access.getBlockMetadata(sideX, y, sideZ) != metadata;
    }

    static boolean isPoweredBlock(Block block) {
        return block == Blocks.redstone_torch || block == Blocks.powered_repeater
                || block == Blocks.powered_comparator
                || block == Blocks.lit_redstone_lamp;
    }
}
