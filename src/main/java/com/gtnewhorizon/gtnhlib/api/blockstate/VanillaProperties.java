package com.gtnewhorizon.gtnhlib.api.blockstate;

import static net.minecraftforge.common.util.ForgeDirection.DOWN;
import static net.minecraftforge.common.util.ForgeDirection.EAST;
import static net.minecraftforge.common.util.ForgeDirection.NORTH;
import static net.minecraftforge.common.util.ForgeDirection.SOUTH;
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
import net.minecraft.block.BlockDoublePlant;
import net.minecraft.block.BlockFence;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockFire;
import net.minecraft.block.BlockFlowerPot;
import net.minecraft.block.BlockHopper;
import net.minecraft.block.BlockLadder;
import net.minecraft.block.BlockPane;
import net.minecraft.block.BlockPistonBase;
import net.minecraft.block.BlockPistonExtension;
import net.minecraft.block.BlockPumpkin;
import net.minecraft.block.BlockQuartz;
import net.minecraft.block.BlockRedstoneLight;
import net.minecraft.block.BlockRedstoneWire;
import net.minecraft.block.BlockRotatedPillar;
import net.minecraft.block.BlockSign;
import net.minecraft.block.BlockSkull;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.BlockStem;
import net.minecraft.block.BlockTorch;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.BlockWall;
import net.minecraft.init.Blocks;
import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.ApiStatus;

import com.gtnewhorizon.gtnhlib.geometry.Axis;

/**
 * The properties of vanilla blocks. A mod's block that extends a vanilla class has the properties of that class too. If
 * a block or a mod defines a property with the same name or the same metadata bits, the block has only that property.
 */
public final class VanillaProperties {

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
            .ofEnum("facing", WEST, VanillaPropertyReaders::readDoorFacing);
    /** The direction of the block that a lever is attached to. */
    public static final ContextualProperty<ForgeDirection> LEVER_FACING = ContextualProperty
            .ofEnum("facing", UP, VanillaPropertyReaders::readLeverFacing);
    public static final ContextualProperty<ForgeDirection> RAIL_FACING = ContextualProperty
            .ofEnum("facing", NORTH, VanillaPropertyReaders::readRailFacing);

    /** {@link Half#TOP} for upside down stairs. */
    public static final MetaProperty<Half> STAIRS_HALF = MetaProperty.ofEnum("half", 0b0100, Half.BOTTOM, Half.TOP);
    public static final ContextualProperty<StairsShape> STAIRS_SHAPE = ContextualProperty
            .ofEnum("shape", StairsShape.STRAIGHT, VanillaPropertyReaders::readStairsShape);
    public static final MetaProperty<ForgeDirection> TRAPDOOR_UP = MetaProperty.ofEnum("up", 0b1000, DOWN, UP);

    /**
     * Whether a single slab is in the upper half. A double slab doesn't have this property. {@link #SLAB_TYPE} works
     * for both.
     */
    public static final MetaProperty<Boolean> SLAB_TOP = MetaProperty.ofBoolean("top", 0b1000);
    public static final ContextualProperty<SlabType> SLAB_TYPE = ContextualProperty
            .ofEnum("type", SlabType.BOTTOM, VanillaPropertyReaders::readSlabType);

    /** The axis of a log or a hay bale. {@link Axis#UNKNOWN} for a log with bark on all sides. */
    public static final MetaProperty<Axis> AXIS = MetaProperty
            .ofEnum("axis", 0b1100, Axis.Y, Axis.X, Axis.Z, Axis.UNKNOWN);
    /** {@link Axis#UNKNOWN} for quartz other than pillars. */
    public static final ContextualProperty<Axis> QUARTZ_AXIS = ContextualProperty
            .ofEnum("axis", Axis.UNKNOWN, VanillaPropertyReaders::readQuartzAxis);
    /** {@link Axis#UNKNOWN} for a lever on a wall. */
    public static final ContextualProperty<Axis> LEVER_AXIS = ContextualProperty
            .ofEnum("axis", Axis.UNKNOWN, VanillaPropertyReaders::readLeverAxis);

    // powered, detector and activator rails, buttons, levers, pistons, unpowered comparators and tripwire hooks
    public static final MetaProperty<Boolean> POWERED = MetaProperty.ofBoolean("powered", 0b1000);
    public static final ContextualProperty<Boolean> PRESSURE_PLATE_POWERED = ContextualProperty
            .ofBoolean("powered", false, (access, x, y, z, state) -> state.getMetadata() != 0);
    /** Redstone torches, repeaters, comparators and redstone lamps have a separate block for the powered state. */
    public static final ContextualProperty<Boolean> POWERED_BLOCK = ContextualProperty.ofBoolean(
            "powered",
            false,
            (access, x, y, z, state) -> VanillaPropertyReaders.isPoweredBlock(state.getBlock()));
    public static final ContextualProperty<Boolean> FURNACE_LIT = ContextualProperty
            .ofBoolean("lit", false, (access, x, y, z, state) -> state.getBlock() == Blocks.lit_furnace);

    // fence gates and trapdoors
    public static final MetaProperty<Boolean> OPEN = MetaProperty.ofBoolean("open", 0b0100);
    public static final ContextualProperty<Boolean> DOOR_OPEN = ContextualProperty
            .ofBoolean("open", false, VanillaPropertyReaders::readDoorOpen);
    public static final ContextualProperty<DoorHinge> DOOR_HINGE = ContextualProperty
            .ofEnum("hinge", DoorHinge.LEFT, VanillaPropertyReaders::readDoorHinge);

    public static final MetaProperty<AnvilDamage> ANVIL_DAMAGE = MetaProperty
            .ofEnum("damage", 0b1100, AnvilDamage.values());
    public static final MetaProperty<ComparatorMode> COMPARATOR_MODE = MetaProperty
            .ofEnum("mode", 0b0100, ComparatorMode.values());
    /** One less than the delay in redstone ticks. */
    public static final MetaProperty<Integer> REPEATER_DELAY = MetaProperty.ofInteger("delay", 0, 3, 0b1100);
    public static final MetaProperty<Boolean> TRIPWIRE_HOOK_CONNECTED = MetaProperty.ofBoolean("connected", 0b0100);
    public static final MetaProperty<Integer> REDSTONE_POWER = MetaProperty.ofInteger("power", 0, 15, 0b1111);
    public static final ContextualProperty<RailMode> RAIL_MODE = ContextualProperty
            .ofEnum("mode", RailMode.NONE, VanillaPropertyReaders::readRailMode);

    /** Degrees, in steps of 22.5. */
    public static final ContextualProperty<Float> SIGN_ROTATION = ContextualProperty
            .ofUnlisted("rotation", String::valueOf, Float::valueOf, 0F, VanillaPropertyReaders::readSignRotation);
    /** The lines of a sign, separated by {@code \n}. */
    public static final ContextualProperty<String> SIGN_TEXT = ContextualProperty
            .ofUnlisted("text", text -> text, text -> text, "", VanillaPropertyReaders::readSignText);
    /** Degrees, rounded down. */
    public static final ContextualProperty<Integer> SKULL_ROTATION = ContextualProperty
            .ofUnlisted("rotation", String::valueOf, Integer::valueOf, 0, VanillaPropertyReaders::readSkullRotation);

    // fences, panes and walls
    public static final ContextualProperty<Boolean> CONNECTED_EAST = VanillaPropertyReaders.createConnection(EAST);
    public static final ContextualProperty<Boolean> CONNECTED_NORTH = VanillaPropertyReaders.createConnection(NORTH);
    public static final ContextualProperty<Boolean> CONNECTED_SOUTH = VanillaPropertyReaders.createConnection(SOUTH);
    public static final ContextualProperty<Boolean> CONNECTED_WEST = VanillaPropertyReaders.createConnection(WEST);
    /** Whether a wall has a post. A straight wall with air above doesn't have one. */
    public static final ContextualProperty<Boolean> WALL_POST = ContextualProperty
            .ofBoolean("up", true, VanillaPropertyReaders::hasWallPost);
    /** Whether a fence gate is between two cobblestone walls. Such a gate is lower. */
    public static final ContextualProperty<Boolean> FENCE_GATE_IN_WALL = ContextualProperty
            .ofBoolean("in_wall", false, VanillaPropertyReaders::isGateInWall);

    /** The metadata of the lower half. */
    public static final ContextualProperty<Integer> DOUBLE_PLANT_VARIANT = ContextualProperty.ofInteger(
            "variant",
            0,
            7,
            VanillaPropertyReaders.DOUBLE_TALL_GRASS,
            VanillaPropertyReaders::readDoublePlantVariant);
    /** The name of the plant, or {@code none} for an empty pot. */
    public static final ContextualProperty<String> FLOWER_POT_ITEM = ContextualProperty.ofUnlisted(
            "item",
            itemName -> itemName,
            VanillaPropertyReaders::parsePlantName,
            VanillaPropertyReaders.NO_PLANT,
            VanillaPropertyReaders::readFlowerPotItem);
    public static final ContextualProperty<Integer> FLOWER_POT_ITEM_METADATA = ContextualProperty.ofUnlisted(
            "item_meta",
            String::valueOf,
            Integer::valueOf,
            0,
            VanillaPropertyReaders::readFlowerPotItemMetadata);
    /** The direction of the fruit. {@code up} for a stem without a fruit. */
    public static final ContextualProperty<ForgeDirection> STEM_FACING = ContextualProperty
            .ofEnum("facing", UP, VanillaPropertyReaders::readStemFacing);

    // the sides where fire burns. Each is false for fire that stands on a block
    public static final ContextualProperty<Boolean> FIRE_EAST = VanillaPropertyReaders.createFireSide(EAST);
    public static final ContextualProperty<Boolean> FIRE_NORTH = VanillaPropertyReaders.createFireSide(NORTH);
    public static final ContextualProperty<Boolean> FIRE_SOUTH = VanillaPropertyReaders.createFireSide(SOUTH);
    public static final ContextualProperty<Boolean> FIRE_UP = VanillaPropertyReaders.createFireSide(UP);
    public static final ContextualProperty<Boolean> FIRE_WEST = VanillaPropertyReaders.createFireSide(WEST);

    public static final ContextualProperty<WireConnection> WIRE_EAST = VanillaPropertyReaders
            .createWireConnection(EAST, 3);
    public static final ContextualProperty<WireConnection> WIRE_NORTH = VanillaPropertyReaders
            .createWireConnection(NORTH, 2);
    public static final ContextualProperty<WireConnection> WIRE_SOUTH = VanillaPropertyReaders
            .createWireConnection(SOUTH, 0);
    public static final ContextualProperty<WireConnection> WIRE_WEST = VanillaPropertyReaders
            .createWireConnection(WEST, 1);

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
        define(BlockFenceGate.class, VanillaPropertyPlacers::placeGateWalls, FENCE_GATE_IN_WALL);
        define(
                BlockFence.class,
                VanillaPropertyPlacers::placeConnections,
                CONNECTED_EAST,
                CONNECTED_NORTH,
                CONNECTED_SOUTH,
                CONNECTED_WEST);
        define(
                BlockPane.class,
                VanillaPropertyPlacers::placeConnections,
                CONNECTED_EAST,
                CONNECTED_NORTH,
                CONNECTED_SOUTH,
                CONNECTED_WEST);
        define(
                BlockWall.class,
                VanillaPropertyPlacers::placeConnections,
                CONNECTED_EAST,
                CONNECTED_NORTH,
                CONNECTED_SOUTH,
                CONNECTED_WEST);
        define(BlockWall.class, VanillaPropertyPlacers::placeAboveWall, WALL_POST);
        define(BlockTrapDoor.class, TRAPDOOR_FACING, OPEN, TRAPDOOR_UP);
        define(BlockDoor.class, VanillaPropertyPlacers::placeOtherDoorHalf, DOOR_FACING, DOOR_OPEN, DOOR_HINGE);
        define(BlockAnvil.class, ANVIL_FACING, ANVIL_DAMAGE);

        define(BlockRotatedPillar.class, AXIS);
        define(BlockQuartz.class, QUARTZ_AXIS);
        define(BlockSlab.class, SLAB_TYPE);
        BlockStates.defineProperties(BlockSlab.class, (slab, properties) -> {
            boolean isDoubleSlab = slab.isOpaqueCube();
            if (!isDoubleSlab) {
                addUnlessConflicting(properties, SLAB_TOP);
            }
        });
        define(BlockStairs.class, STAIRS_HALF);
        define(BlockStairs.class, VanillaPropertyPlacers::placeCornerStairs, STAIRS_SHAPE);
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
        define(BlockRedstoneWire.class, REDSTONE_POWER);
        define(
                BlockRedstoneWire.class,
                VanillaPropertyPlacers::placeWires,
                WIRE_EAST,
                WIRE_NORTH,
                WIRE_SOUTH,
                WIRE_WEST);
        define(
                BlockFire.class,
                VanillaPropertyPlacers::placeBurningBlocks,
                FIRE_EAST,
                FIRE_NORTH,
                FIRE_SOUTH,
                FIRE_UP,
                FIRE_WEST);
        define(BlockDoublePlant.class, VanillaPropertyPlacers::placeLowerPlantHalf, DOUBLE_PLANT_VARIANT);
        define(
                BlockFlowerPot.class,
                VanillaPropertyPlacers::placePottedPlant,
                FLOWER_POT_ITEM,
                FLOWER_POT_ITEM_METADATA);
        define(BlockStem.class, VanillaPropertyPlacers::placeFruit, STEM_FACING);
        define(Blocks.tripwire_hook, REPEATER_FACING, POWERED, TRIPWIRE_HOOK_CONNECTED);
        define(Blocks.unpowered_comparator, REPEATER_FACING, COMPARATOR_MODE, POWERED);
        define(Blocks.powered_comparator, REPEATER_FACING, COMPARATOR_MODE);

        Consumer<PropertyDefinition.Builder> poweredBlock = properties -> {
            if (addUnlessConflicting(properties, POWERED_BLOCK)) {
                properties.addItemReader((stack, state) -> {
                    Block block = state.getState().getBlock();
                    return state.with(POWERED_BLOCK, VanillaPropertyReaders.isPoweredBlock(block));
                });
            }
        };
        for (Block repeater : new Block[] { Blocks.unpowered_repeater, Blocks.powered_repeater }) {
            define(repeater, REPEATER_FACING, REPEATER_DELAY);
            BlockStates.defineProperties(repeater, poweredBlock);
        }
        BlockStates.defineProperties(Blocks.powered_comparator, poweredBlock);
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

    private static void define(Class<? extends Block> blockClass, IContextualPlacer placer, BlockProperty<?>... added) {
        BlockStates.defineProperties(blockClass, properties -> {
            if (addUnlessConflicting(properties, added)) {
                properties.addPlacer(placer);
            }
        });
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

    public enum DoorHinge {
        LEFT,
        RIGHT
    }

    public enum WireConnection {
        NONE,
        SIDE,
        /** The wire climbs the block on that side. */
        UP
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
