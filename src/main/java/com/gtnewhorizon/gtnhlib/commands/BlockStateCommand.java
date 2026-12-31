package com.gtnewhorizon.gtnhlib.commands;

import static com.gtnewhorizon.gtnhlib.util.CommandUtils.argument;
import static com.gtnewhorizon.gtnhlib.util.CommandUtils.literal;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.MovingObjectPosition.MovingObjectType;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import com.gtnewhorizon.gtnhlib.api.blockstate.BlockProperty;
import com.gtnewhorizon.gtnhlib.api.blockstate.BlockState;
import com.gtnewhorizon.gtnhlib.api.blockstate.BlockStates;
import com.gtnewhorizon.gtnhlib.api.blockstate.ContextualState;
import com.gtnewhorizon.gtnhlib.api.blockstate.PropertyDefinition;
import com.gtnewhorizon.gtnhlib.api.blockstate.StateProperty;
import com.gtnewhorizon.gtnhlib.brigadier.BrigadierApi;
import com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;

public final class BlockStateCommand {

    private static final String META = "meta";

    private static final String ARG_X = "x";
    private static final String ARG_Y = "y";
    private static final String ARG_Z = "z";
    private static final String ARG_PROPERTY = "property";
    private static final String ARG_VALUE = "value";

    private static final ArgumentType<String> COORDINATE = reader -> {
        int start = reader.getCursor();
        while (reader.canRead() && reader.peek() != ' ') {
            reader.skip();
        }
        return reader.getString().substring(start, reader.getCursor());
    };

    private BlockStateCommand() {}

    public static void register() {
        final String NAME = "blockstate";
        final int PERMISSION_LEVEL = 2;
        BrigadierApi.getCommandDispatcher().register(
                literal(NAME).requires(sender -> sender.canCommandSenderUseCommand(PERMISSION_LEVEL, NAME))
                        .then(addGetArguments(literal("get"), BlockStateCommand::findTargetedBlock))
                        .then(addSetArguments(literal("set"), BlockStateCommand::findTargetedBlock))
                        .then(
                                createCoordinateAction(
                                        "getat",
                                        addGetArguments(argument(ARG_Z, COORDINATE), BlockStateCommand::parsePosition)))
                        .then(
                                createCoordinateAction(
                                        "setat",
                                        addSetArguments(
                                                argument(ARG_Z, COORDINATE),
                                                BlockStateCommand::parsePosition))));
    }

    private static LiteralArgumentBuilder<ICommandSender> createCoordinateAction(String action,
            ArgumentBuilder<ICommandSender, ?> zArgument) {
        return literal(action).then(argument(ARG_X, COORDINATE).then(argument(ARG_Y, COORDINATE).then(zArgument)));
    }

    private static <B extends ArgumentBuilder<ICommandSender, B>> B addGetArguments(B parent,
            Function<CommandContext<ICommandSender>, ChunkCoordinates> locator) {
        return parent.executes(context -> {
            sendValues(context.getSource(), readContextualState(context, locator));
            return Command.SINGLE_SUCCESS;
        }).then(
                argument(ARG_PROPERTY, StringArgumentType.word()).suggests(
                        (context, builder) -> suggestForBlock(
                                context,
                                locator,
                                builder,
                                state -> streamNames(listProperties(state))))
                        .executes(context -> {
                            sendValue(
                                    context.getSource(),
                                    readContextualState(context, locator),
                                    StringArgumentType.getString(context, ARG_PROPERTY));
                            return Command.SINGLE_SUCCESS;
                        }));
    }

    private static <B extends ArgumentBuilder<ICommandSender, B>> B addSetArguments(B parent,
            Function<CommandContext<ICommandSender>, ChunkCoordinates> locator) {
        return parent.then(
                argument(ARG_PROPERTY, StringArgumentType.word()).suggests(
                        (context, builder) -> suggestForBlock(
                                context,
                                locator,
                                builder,
                                state -> streamNames(state.getDefinition().getStateProperties())))
                        .then(
                                argument(ARG_VALUE, StringArgumentType.word())
                                        .suggests(
                                                (context, builder) -> suggestForBlock(
                                                        context,
                                                        locator,
                                                        builder,
                                                        state -> streamValueNames(
                                                                state,
                                                                StringArgumentType.getString(context, ARG_PROPERTY))))
                                        .executes(context -> {
                                            setValue(
                                                    context.getSource(),
                                                    locator.apply(context),
                                                    StringArgumentType.getString(context, ARG_PROPERTY),
                                                    StringArgumentType.getString(context, ARG_VALUE));
                                            return Command.SINGLE_SUCCESS;
                                        })));
    }

    private static ContextualState readContextualState(CommandContext<ICommandSender> context,
            Function<CommandContext<ICommandSender>, ChunkCoordinates> locator) {
        ChunkCoordinates position = locator.apply(context);
        World world = context.getSource().getEntityWorld();
        return BlockStates.getContextualState(world, position.posX, position.posY, position.posZ);
    }

    private static CompletableFuture<Suggestions> suggestForBlock(CommandContext<ICommandSender> context,
            Function<CommandContext<ICommandSender>, ChunkCoordinates> locator, SuggestionsBuilder builder,
            Function<BlockState, Stream<String>> lister) {
        final int MAX_SUGGESTIONS = 100;
        try {
            BlockState state = readState(context.getSource().getEntityWorld(), locator.apply(context));
            lister.apply(state).filter(name -> name.startsWith(builder.getRemaining())).limit(MAX_SUGGESTIONS)
                    .forEach(builder::suggest);
        } catch (CommandException ignored) {}
        return builder.buildFuture();
    }

    private static Stream<String> streamNames(List<? extends BlockProperty<?>> properties) {
        return Stream.concat(Stream.of(META), properties.stream().map(BlockProperty::getName));
    }

    private static Stream<String> streamValueNames(BlockState state, String name) {
        return !META.equals(name) && findProperty(state, name) instanceof StateProperty<?>property
                ? streamValueNames(property)
                : Stream.empty();
    }

    private static <T> Stream<String> streamValueNames(BlockProperty<T> property) {
        return property.getValues().stream().map(property::getValueName);
    }

    private static ChunkCoordinates findTargetedBlock(CommandContext<ICommandSender> context) {
        EntityPlayerMP player = CommandBase.getCommandSenderAsPlayer(context.getSource());
        double reach = player.theItemInWorldManager.getBlockReachDistance();
        Vec3 eyes = Vec3.createVectorHelper(player.posX, player.posY + player.getEyeHeight(), player.posZ);
        Vec3 look = player.getLook(1);
        Vec3 end = eyes.addVector(look.xCoord * reach, look.yCoord * reach, look.zCoord * reach);
        MovingObjectPosition hit = player.worldObj.rayTraceBlocks(eyes, end, true);
        if (hit == null || hit.typeOfHit != MovingObjectType.BLOCK) {
            throw new CommandException("gtnhlib.chat.blockstate.no_block");
        }
        return new ChunkCoordinates(hit.blockX, hit.blockY, hit.blockZ);
    }

    private static ChunkCoordinates parsePosition(CommandContext<ICommandSender> context) {
        ChunkCoordinates origin = context.getSource().getPlayerCoordinates();
        int x = parseCoordinate(context, origin.posX, ARG_X);
        int y = parseCoordinate(context, origin.posY, ARG_Y);
        int z = parseCoordinate(context, origin.posZ, ARG_Z);
        if (!context.getSource().getEntityWorld().blockExists(x, y, z)) {
            throw new CommandException("gtnhlib.chat.blockstate.not_loaded");
        }
        return new ChunkCoordinates(x, y, z);
    }

    private static int parseCoordinate(CommandContext<ICommandSender> context, int origin, String argumentName) {
        String rawCoordinate = StringArgumentType.getString(context, argumentName);
        return MathHelper.floor_double(CommandBase.func_110666_a(context.getSource(), origin, rawCoordinate));
    }

    private static BlockState readState(World world, ChunkCoordinates position) {
        return BlockStates.getState(world, position.posX, position.posY, position.posZ);
    }

    private static void setValue(ICommandSender sender, ChunkCoordinates position, String name, String valueName) {
        final int NOTIFY_AND_SEND = 3;
        World world = sender.getEntityWorld();
        BlockState state = readState(world, position);
        BlockState changed;
        if (META.equals(name)) {
            changed = state.withMetadata(CommandBase.parseIntBounded(sender, valueName, 0, BlockStates.MAX_METADATA));
        } else if (findProperty(state, name) instanceof StateProperty<?>property) {
            changed = withValue(state, property, valueName);
        } else {
            throw new CommandException("gtnhlib.chat.blockstate.not_stored", name);
        }
        BlockStates.setState(world, position.posX, position.posY, position.posZ, changed, NOTIFY_AND_SEND);
    }

    private static BlockProperty<?> findProperty(BlockState state, String name) {
        for (BlockProperty<?> property : listProperties(state)) {
            if (property.getName().equals(name)) {
                return property;
            }
        }
        throw new CommandException("gtnhlib.chat.blockstate.no_property", name);
    }

    private static List<BlockProperty<?>> listProperties(BlockState state) {
        PropertyDefinition definition = state.getDefinition();
        List<BlockProperty<?>> properties = new ArrayList<>(definition.getStateProperties());
        properties.addAll(definition.getContextualProperties());
        return properties;
    }

    private static <T> BlockState withValue(BlockState state, StateProperty<T> property, String valueName) {
        T value = property.findValue(valueName);
        if (value == null) {
            throw new CommandException(
                    "gtnhlib.chat.blockstate.no_value",
                    property.getName(),
                    valueName,
                    describeValues(property));
        }
        return state.with(property, value);
    }

    private static <T> IChatComponent describeValues(StateProperty<T> property) {
        List<T> values = property.getValues();
        T first = values.get(0);
        if (first instanceof Integer) {
            return new ChatComponentTranslation("gtnhlib.chat.blockstate.range", first, values.get(values.size() - 1));
        }
        return new ChatComponentText(streamValueNames(property).collect(Collectors.joining(", ")));
    }

    private static void sendValues(ICommandSender sender, ContextualState state) {
        sender.addChatMessage(new ChatComponentTranslation("gtnhlib.chat.blockstate.header"));
        sender.addChatMessage(formatMetadata(state));
        for (BlockProperty<?> property : listProperties(state.getState())) {
            if (!state.getValueName(property).isEmpty()) {
                sender.addChatMessage(formatValue(state, property));
            }
        }
    }

    private static void sendValue(ICommandSender sender, ContextualState state, String name) {
        sender.addChatMessage(
                META.equals(name) ? formatMetadata(state) : formatValue(state, findProperty(state.getState(), name)));
    }

    private static IChatComponent formatMetadata(ContextualState state) {
        final int MIN_BITS = 4;
        int metadata = state.getState().getMetadata();
        IChatComponent line = new ChatComponentTranslation(
                "gtnhlib.chat.blockstate.meta",
                metadata,
                NumberFormatUtil.toBinaryString(metadata, MIN_BITS));
        line.getChatStyle().setColor(EnumChatFormatting.YELLOW);
        return line;
    }

    private static IChatComponent formatValue(ContextualState state, BlockProperty<?> property) {
        IChatComponent name = new ChatComponentText(property.getName());
        if (!(property instanceof StateProperty)) {
            name.getChatStyle().setColor(EnumChatFormatting.DARK_RED);
        }
        IChatComponent value = new ChatComponentText(state.getValueName(property));
        value.getChatStyle().setColor(getValueColor(state.get(property)));
        return new ChatComponentTranslation("gtnhlib.chat.blockstate.value", name, value);
    }

    private static EnumChatFormatting getValueColor(Object value) {
        if (value instanceof Boolean isTrue) {
            return isTrue ? EnumChatFormatting.GREEN : EnumChatFormatting.RED;
        }
        if (value instanceof Integer) {
            return EnumChatFormatting.YELLOW;
        }
        if (value instanceof Float) {
            return EnumChatFormatting.LIGHT_PURPLE;
        }
        return value instanceof Enum ? EnumChatFormatting.DARK_AQUA : EnumChatFormatting.AQUA;
    }
}
