package com.gtnewhorizon.gtnhlib.api.blockstate;

import static net.minecraftforge.common.util.ForgeDirection.DOWN;
import static net.minecraftforge.common.util.ForgeDirection.EAST;
import static net.minecraftforge.common.util.ForgeDirection.NORTH;
import static net.minecraftforge.common.util.ForgeDirection.SOUTH;
import static net.minecraftforge.common.util.ForgeDirection.UNKNOWN;
import static net.minecraftforge.common.util.ForgeDirection.UP;
import static net.minecraftforge.common.util.ForgeDirection.WEST;

import java.util.function.Consumer;

import net.minecraft.block.Block;
import net.minecraft.block.BlockAnvil;
import net.minecraft.block.BlockBasePressurePlate;
import net.minecraft.block.BlockButton;
import net.minecraft.block.BlockChest;
import net.minecraft.block.BlockDispenser;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockHopper;
import net.minecraft.block.BlockLadder;
import net.minecraft.block.BlockPistonBase;
import net.minecraft.block.BlockPistonExtension;
import net.minecraft.block.BlockPumpkin;
import net.minecraft.block.BlockQuartz;
import net.minecraft.block.BlockRailBase;
import net.minecraft.block.BlockRedstoneLight;
import net.minecraft.block.BlockRotatedPillar;
import net.minecraft.block.BlockSign;
import net.minecraft.block.BlockSkull;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.BlockTorch;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import com.gtnewhorizon.gtnhlib.blockstate.mixin.BlockSkullExt;
import com.gtnewhorizon.gtnhlib.geometry.Axis;

/**
 * The properties of vanilla blocks. A mod's block that extends a vanilla class has the properties of that class too. If
 * such a block defines a property with the same name or the same metadata bits, the block has only its own property.
 */
public final class VanillaProperties {

    // signs and skulls
    private static final int ROTATION_STEPS = 16;

    // pistons, dispensers, droppers and hoppers
    public static final MetaProperty<ForgeDirection> FACING = MetaProperty
            .ofEnum("facing", 0b0111, DOWN, UP, NORTH, SOUTH, WEST, EAST);
    // chests, furnaces, ladders and wall signs
    public static final MetaProperty<ForgeDirection> HORIZONTAL_FACING = MetaProperty
            .ofEnum("facing", 0b0111, null, null, NORTH, SOUTH, WEST, EAST);
    /** The direction of the block that a torch or a button is attached to. */
    public static final MetaProperty<ForgeDirection> ATTACHED_FACING = MetaProperty
            .ofEnum("facing", 0b0111, UP, WEST, EAST, NORTH, SOUTH, DOWN);
    // pumpkins and fence gates
    public static final MetaProperty<ForgeDirection> PUMPKIN_FACING = MetaProperty
            .ofEnum("facing", 0b0011, SOUTH, WEST, NORTH, EAST);
    // repeaters, comparators and tripwire hooks
    public static final MetaProperty<ForgeDirection> REPEATER_FACING = MetaProperty
            .ofEnum("facing", 0b0011, NORTH, EAST, SOUTH, WEST);
    public static final MetaProperty<ForgeDirection> ANVIL_FACING = MetaProperty
            .ofEnum("facing", 0b0011, WEST, NORTH, EAST, SOUTH);
    public static final MetaProperty<ForgeDirection> TRAPDOOR_FACING = MetaProperty
            .ofEnum("facing", 0b0011, NORTH, SOUTH, WEST, EAST);
    public static final MetaProperty<ForgeDirection> STAIRS_FACING = MetaProperty
            .ofEnum("facing", 0b0011, EAST, WEST, SOUTH, NORTH);
    /** {@link ForgeDirection#UNKNOWN} for an upper half without a lower half. */
    public static final ContextualProperty<ForgeDirection> DOOR_FACING = ContextualProperty
            .ofEnum("facing", WEST, VanillaProperties::readDoorFacing);
    /** The direction of the block that a lever is attached to. */
    public static final ContextualProperty<ForgeDirection> LEVER_FACING = ContextualProperty
            .ofEnum("facing", UP, (access, x, y, z, state) -> readLeverFacing(state.getMetadata()));
    public static final ContextualProperty<ForgeDirection> RAIL_FACING = ContextualProperty
            .ofEnum("facing", NORTH, (access, x, y, z, state) -> readRailFacing(state));

    /** {@link Half#TOP} for upside down stairs. */
    public static final MetaProperty<Half> STAIRS_HALF = MetaProperty.ofEnum("half", 0b0100, Half.BOTTOM, Half.TOP);
    public static final ContextualProperty<StairsShape> STAIRS_SHAPE = ContextualProperty.ofEnum(
            "shape",
            StairsShape.STRAIGHT,
            (access, x, y, z, state) -> readStairsShape(access, x, y, z, state.getMetadata()));
    public static final MetaProperty<ForgeDirection> TRAPDOOR_UP = MetaProperty.ofEnum("up", 0b1000, DOWN, UP);

    /**
     * Whether a single slab is in the upper half. Don't use this for a double slab, which stores something else in the
     * same bit. {@link #SLAB_TYPE} works for both.
     */
    public static final MetaProperty<Boolean> SLAB_TOP = MetaProperty.ofBoolean("top", 0b1000);
    public static final ContextualProperty<SlabType> SLAB_TYPE = ContextualProperty
            .ofEnum("type", SlabType.BOTTOM, (access, x, y, z, state) -> readSlabType(state));

    // logs and hay bales
    public static final MetaProperty<Axis> AXIS = MetaProperty.ofEnum("axis", 0b1100, Axis.Y, Axis.X, Axis.Z);
    /** {@link Axis#UNKNOWN} for quartz other than pillars. */
    public static final ContextualProperty<Axis> QUARTZ_AXIS = ContextualProperty
            .ofEnum("axis", Axis.UNKNOWN, (access, x, y, z, state) -> readQuartzAxis(state.getMetadata()));
    /** {@link Axis#UNKNOWN} for a lever on a wall. */
    public static final ContextualProperty<Axis> LEVER_AXIS = ContextualProperty
            .ofEnum("axis", Axis.UNKNOWN, (access, x, y, z, state) -> readLeverAxis(state.getMetadata()));

    // powered, detector and activator rails, buttons, levers, pistons, comparators and tripwire hooks
    public static final MetaProperty<Boolean> POWERED = MetaProperty.ofBoolean("powered", 0b1000);
    public static final ContextualProperty<Boolean> PRESSURE_PLATE_POWERED = ContextualProperty
            .ofBoolean("powered", false, (access, x, y, z, state) -> state.getMetadata() != 0);
    /** Redstone torches, repeaters and redstone lamps have a separate block for the powered state. */
    public static final ContextualProperty<Boolean> POWERED_BLOCK = ContextualProperty
            .ofBoolean("powered", false, (access, x, y, z, state) -> isPoweredBlock(state.getBlock()));
    public static final ContextualProperty<Boolean> FURNACE_LIT = ContextualProperty
            .ofBoolean("lit", false, (access, x, y, z, state) -> state.getBlock() == Blocks.lit_furnace);

    // fence gates and trapdoors
    public static final MetaProperty<Boolean> OPEN = MetaProperty.ofBoolean("open", 0b0100);
    public static final ContextualProperty<Boolean> DOOR_OPEN = ContextualProperty
            .ofBoolean("open", false, VanillaProperties::readDoorOpen);

    public static final MetaProperty<AnvilDamage> ANVIL_DAMAGE = MetaProperty
            .ofEnum("damage", 0b1100, AnvilDamage.values());
    public static final MetaProperty<ComparatorMode> COMPARATOR_MODE = MetaProperty
            .ofEnum("mode", 0b0100, ComparatorMode.values());
    /** One less than the delay in redstone ticks. */
    public static final MetaProperty<Integer> REPEATER_DELAY = MetaProperty.ofInteger("delay", 0, 3, 0b1100);
    public static final MetaProperty<Boolean> TRIPWIRE_HOOK_CONNECTED = MetaProperty.ofBoolean("connected", 0b0100);
    public static final MetaProperty<Integer> REDSTONE_POWER = MetaProperty.ofInteger("power", 0, 15, 0b1111);
    public static final ContextualProperty<RailMode> RAIL_MODE = ContextualProperty
            .ofEnum("mode", RailMode.NONE, (access, x, y, z, state) -> readRailMode(state));

    /** Degrees, in steps of 22.5. */
    public static final ContextualProperty<Float> SIGN_ROTATION = ContextualProperty.ofUnlisted(
            "rotation",
            String::valueOf,
            0F,
            (access, x, y, z, state) -> state.getMetadata() * 360F / ROTATION_STEPS);
    /** The lines of a sign, separated by {@code \n}. */
    public static final ContextualProperty<String> SIGN_TEXT = ContextualProperty
            .ofUnlisted("text", text -> text, "", (access, x, y, z, state) -> readSignText(access, x, y, z));
    /** Degrees, rounded down. */
    public static final ContextualProperty<Integer> SKULL_ROTATION = ContextualProperty
            .ofUnlisted("rotation", String::valueOf, 0, (access, x, y, z, state) -> readSkullRotation(access, x, y, z));

    private VanillaProperties() {}

    /** Adds the properties to the vanilla blocks. Call this once, in GTNHLib's preInit. */
    @ApiStatus.Internal
    public static void define() {
        define(BlockPistonBase.class, FACING, POWERED);
        define(BlockPistonExtension.class, FACING);
        define(BlockDispenser.class, FACING);
        define(BlockHopper.class, FACING);
        define(BlockChest.class, HORIZONTAL_FACING);
        define(BlockLadder.class, HORIZONTAL_FACING);
        for (Block furnace : new Block[] { Blocks.furnace, Blocks.lit_furnace }) {
            define(furnace, HORIZONTAL_FACING, FURNACE_LIT);
        }
        define(BlockSign.class, SIGN_TEXT);
        define(Blocks.wall_sign, HORIZONTAL_FACING);
        define(Blocks.standing_sign, SIGN_ROTATION);
        define(BlockSkull.class, SKULL_ROTATION);

        define(BlockTorch.class, ATTACHED_FACING);
        define(BlockButton.class, ATTACHED_FACING, POWERED);
        define(Blocks.lever, LEVER_FACING, LEVER_AXIS, POWERED);
        define(BlockPumpkin.class, PUMPKIN_FACING);
        define(BlockFenceGate.class, PUMPKIN_FACING, OPEN);
        define(BlockTrapDoor.class, TRAPDOOR_FACING, OPEN, TRAPDOOR_UP);
        define(BlockDoor.class, DOOR_FACING, DOOR_OPEN);
        define(BlockAnvil.class, ANVIL_FACING, ANVIL_DAMAGE);

        define(BlockRotatedPillar.class, AXIS);
        define(BlockQuartz.class, QUARTZ_AXIS);
        define(BlockSlab.class, SLAB_TOP, SLAB_TYPE);
        define(BlockStairs.class, STAIRS_HALF, STAIRS_SHAPE);
        BlockStates.defineProperties(BlockStairs.class, properties -> {
            if (addUnlessConflicting(properties, STAIRS_FACING)) {
                properties.addItemReader((stack, state) -> state.with(STAIRS_FACING, WEST));
            }
        });

        define(Blocks.rail, RAIL_FACING, RAIL_MODE);
        for (Block rail : new Block[] { Blocks.golden_rail, Blocks.detector_rail, Blocks.activator_rail }) {
            define(rail, RAIL_FACING, RAIL_MODE, POWERED);
        }
        define(BlockBasePressurePlate.class, PRESSURE_PLATE_POWERED);
        define(Blocks.redstone_wire, REDSTONE_POWER);
        define(Blocks.tripwire_hook, REPEATER_FACING, POWERED, TRIPWIRE_HOOK_CONNECTED);
        for (Block comparator : new Block[] { Blocks.unpowered_comparator, Blocks.powered_comparator }) {
            define(comparator, REPEATER_FACING, COMPARATOR_MODE, POWERED);
        }

        Consumer<PropertyDefinition.Builder> poweredBlock = properties -> {
            if (addUnlessConflicting(properties, POWERED_BLOCK)) {
                properties.addItemReader(
                        (stack, state) -> state.with(POWERED_BLOCK, isPoweredBlock(state.getState().getBlock())));
            }
        };
        for (Block repeater : new Block[] { Blocks.unpowered_repeater, Blocks.powered_repeater }) {
            define(repeater, REPEATER_FACING, REPEATER_DELAY);
            BlockStates.defineProperties(repeater, poweredBlock);
        }
        for (Block torch : new Block[] { Blocks.unlit_redstone_torch, Blocks.redstone_torch }) {
            BlockStates.defineProperties(torch, poweredBlock);
        }
        BlockStates.defineProperties(BlockRedstoneLight.class, poweredBlock);
    }

    private static void define(Block block, BlockProperty<?>... added) {
        BlockStates.defineProperties(block, properties -> addUnlessConflicting(properties, added));
    }

    private static void define(Class<? extends Block> blockClass, BlockProperty<?>... added) {
        BlockStates.defineProperties(blockClass, properties -> addUnlessConflicting(properties, added));
    }

    /** Returns whether each property was added. */
    private static boolean addUnlessConflicting(PropertyDefinition.Builder properties, BlockProperty<?>... added) {
        boolean isEachAdded = true;
        for (BlockProperty<?> property : added) {
            if (properties.isConflicting(property)) {
                isEachAdded = false;
            } else {
                properties.add(property);
            }
        }
        return isEachAdded;
    }

    private static boolean isPoweredBlock(Block block) {
        return block == Blocks.redstone_torch || block == Blocks.powered_repeater || block == Blocks.lit_redstone_lamp;
    }

    private static ForgeDirection readDoorFacing(IBlockAccess access, int x, int y, int z, BlockState state) {
        Integer metadata = findLowerDoorMetadata(access, x, y, z, state);
        if (metadata == null) {
            return UNKNOWN;
        }
        return switch (metadata & 0b0011) {
            case 0 -> WEST;
            case 1 -> NORTH;
            case 2 -> EAST;
            default -> SOUTH;
        };
    }

    private static boolean readDoorOpen(IBlockAccess access, int x, int y, int z, BlockState state) {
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

    private static ForgeDirection readLeverFacing(int metadata) {
        return switch (metadata & 0b0111) {
            case 1 -> WEST;
            case 2 -> EAST;
            case 3 -> NORTH;
            case 4 -> SOUTH;
            case 5, 6 -> DOWN;
            default -> UP;
        };
    }

    private static Axis readLeverAxis(int metadata) {
        return switch (metadata & 0b0111) {
            case 0, 6 -> Axis.X;
            case 5, 7 -> Axis.Z;
            default -> Axis.UNKNOWN;
        };
    }

    private static Axis readQuartzAxis(int metadata) {
        return switch (metadata) {
            case 2 -> Axis.Y;
            case 3 -> Axis.X;
            case 4 -> Axis.Z;
            default -> Axis.UNKNOWN;
        };
    }

    private static SlabType readSlabType(BlockState state) {
        if (state.getBlock().isOpaqueCube()) {
            return SlabType.DOUBLE;
        }
        return (state.getMetadata() & 0b1000) != 0 ? SlabType.TOP : SlabType.BOTTOM;
    }

    private static ForgeDirection readRailFacing(BlockState state) {
        return switch (readRailShape(state)) {
            case 1, 3, 9 -> WEST;
            case 2, 7 -> EAST;
            case 5, 8 -> SOUTH;
            default -> NORTH;
        };
    }

    private static RailMode readRailMode(BlockState state) {
        int shape = readRailShape(state);
        return shape >= 6 ? RailMode.TURNED : shape >= 2 ? RailMode.ASCENDING : RailMode.NONE;
    }

    /** Returns 0 or 1 for a flat rail, 2 to 5 for an ascending rail, and 6 to 9 for a turn. */
    private static int readRailShape(BlockState state) {
        // bit 3 is `powered` for a rail that can't turn
        boolean canTurn = !((BlockRailBase) state.getBlock()).isPowered();
        return canTurn ? state.getMetadata() : state.getMetadata() & 0b0111;
    }

    private static String readSignText(IBlockAccess access, int x, int y, int z) {
        return access.getTileEntity(x, y, z) instanceof TileEntitySign sign ? String.join("\n", sign.signText) : "";
    }

    private static int readSkullRotation(IBlockAccess access, int x, int y, int z) {
        return access.getTileEntity(x, y, z) instanceof BlockSkullExt skull
                ? skull.gtnhlib$getRotation() * 360 / ROTATION_STEPS
                : 0;
    }

    // vanilla's renderer does the same checks, and looks for an outer corner first
    private static StairsShape readStairsShape(IBlockAccess access, int x, int y, int z, int metadata) {
        ForgeDirection facing = STAIRS_FACING.read(metadata);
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
        if (STAIRS_HALF.read(sideMetadata) != STAIRS_HALF.read(metadata)) {
            return null;
        }
        ForgeDirection sideFacing = STAIRS_FACING.read(sideMetadata);
        boolean isSideways = Axis.fromDirection(sideFacing) != Axis.fromDirection(STAIRS_FACING.read(metadata));
        return isSideways ? sideFacing : null;
    }

    private static boolean canTurnStairs(IBlockAccess access, int x, int y, int z, int metadata, ForgeDirection side) {
        int sideX = x + side.offsetX;
        int sideZ = z + side.offsetZ;
        return !(access.getBlock(sideX, y, sideZ) instanceof BlockStairs)
                || access.getBlockMetadata(sideX, y, sideZ) != metadata;
    }

    public enum Half {
        BOTTOM,
        TOP
    }

    public enum StairsShape {
        STRAIGHT,
        INNER_LEFT,
        INNER_RIGHT,
        OUTER_LEFT,
        OUTER_RIGHT
    }

    public enum SlabType {
        BOTTOM,
        TOP,
        DOUBLE
    }

    public enum AnvilDamage {
        UNDAMAGED,
        SLIGHTLY_DAMAGED,
        VERY_DAMAGED,
        BROKEN
    }

    public enum ComparatorMode {
        COMPARATOR,
        SUBTRACTOR
    }

    public enum RailMode {
        NONE,
        ASCENDING,
        TURNED
    }
}
