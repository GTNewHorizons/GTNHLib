package com.gtnewhorizon.gtnhlib.chat.customcomponents;

import java.util.Objects;
import java.util.regex.Pattern;

import net.minecraft.block.Block;
import net.minecraft.event.HoverEvent;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.gtnewhorizon.gtnhlib.chat.AbstractChatComponentCustom;
import com.gtnewhorizon.gtnhlib.chat.ItemHoverNbt;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.ModContainer;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * A block's name, worked out on the reading side, with colours taken out.
 * <p>
 * Uses the block's item where it has one, since plenty of modded blocks (GT machines for one) only name themselves
 * through {@link Item#getItemStackDisplayName}. An item hover of the same block on its style, or a parent's, supplies
 * the stack for NBT based names. Blocks with no item use {@link #nameWithoutItem}.
 * <p>
 * Damage is the item's damage, not world metadata. {@link #at} reads it from a block in the world. Without it the
 * block's own translation comes first, since the item would name whichever variant damage 0 is.
 */
public class ChatComponentBlockName extends AbstractChatComponentCustom {

    /**
     * Registry name of the block. Never {@code null}; an empty string means there is no block to display.
     */
    private String registryName = "";
    /** Damage of the block's item, null when it isn't known. */
    private @Nullable Integer damage;

    // EnumChatFormatting.getTextWithoutFormattingCodes is client only, and servers read names for the console.
    private static final Pattern FORMATTING_CODES = Pattern.compile("(?i)\u00a7[0-9A-FK-OR]");

    public ChatComponentBlockName() {}

    public ChatComponentBlockName(@NotNull Block block) {
        this(Block.blockRegistry.getNameForObject(Objects.requireNonNull(block, "block")));
    }

    /** {@code damage} is the item's damage, as {@link Block#getDamageValue} gives it. Not world metadata. */
    public ChatComponentBlockName(@NotNull Block block, int damage) {
        this(Block.blockRegistry.getNameForObject(Objects.requireNonNull(block, "block")), damage);
    }

    protected ChatComponentBlockName(@NotNull String registryName) {
        this(registryName, null);
    }

    protected ChatComponentBlockName(@NotNull String registryName, @Nullable Integer damage) {
        this.registryName = Objects.requireNonNull(registryName, "registryName");
        this.damage = damage;
    }

    /** Names the block at this position, using the same damage as pick block. */
    public static ChatComponentBlockName at(@NotNull World world, int x, int y, int z) {
        final Block block = world.getBlock(x, y, z);
        return new ChatComponentBlockName(block, block.getDamageValue(world, x, y, z));
    }

    @Override
    public String getID() {
        return "gtnhlib:ChatComponentBlockName";
    }

    @Override
    protected AbstractChatComponentCustom copySelf() {
        // The registry name is immutable, so the copy can safely share it.
        return new ChatComponentBlockName(registryName, damage);
    }

    @Override
    public String getUnformattedTextForChat() {
        final Block block = Block.getBlockFromName(registryName);
        if (block == null)
            return StatCollector.translateToLocalFormatted("gtnhlib.chat.comp.block.error", registryName);
        if (block == Blocks.air) return StatCollector.translateToLocal("gtnhlib.chat.comp.block.air");
        try {
            final Item item = Item.getItemFromBlock(block);
            if (item != null) {
                try {
                    ItemStack stack = hoverStack(item);
                    if (stack == null && damage == null) {
                        final String translated = translatedName(block);
                        if (translated != null) return stripFormatting(translated);
                    }
                    if (stack == null) stack = new ItemStack(item, 1, damage == null ? 0 : damage);
                    return stripFormatting(stack.getDisplayName());
                } catch (Exception e) {
                    // Some items throw for a damage they don't expect. The block's own name still works.
                }
            }
            return stripFormatting(nameWithoutItem(block));
        } catch (Exception e) {
            return StatCollector.translateToLocalFormatted(
                    "gtnhlib.chat.comp.block.error",
                    damage == null ? registryName : registryName + ":" + damage);
        }
    }

    private static String stripFormatting(String text) {
        return FORMATTING_CODES.matcher(text).replaceAll("");
    }

    /** The block's own translation, null if it doesn't have one. */
    private static @Nullable String translatedName(Block block) {
        final String translated = block.getLocalizedName();
        return translated.equals(block.getUnlocalizedName() + ".name") ? null : translated;
    }

    /** The stack in this component's item hover, null if there isn't one or it's of something else. */
    private @Nullable ItemStack hoverStack(Item item) {
        final ItemStack stack = readHoverStack();
        // Hovers are inherited, so it can be a parent's, like the tool that broke this block.
        if (stack == null || stack.getItem() != item) return null;
        return damage == null || stack.getItemDamage() == damage ? stack : null;
    }

    private @Nullable ItemStack readHoverStack() {
        final HoverEvent hover = getChatStyle().getChatHoverEvent();
        if (hover == null || hover.getAction() != HoverEvent.Action.SHOW_ITEM) return null;
        final String text = hover.getValue().getUnformattedText();
        if (ItemHoverNbt.isEncoded(text)) {
            final NBTTagCompound tag = ItemHoverNbt.decode(text);
            return tag == null ? null : ItemStack.loadItemStackFromNBT(tag);
        }
        try {
            final NBTBase nbt = JsonToNBT.func_150315_a(text);
            return nbt instanceof NBTTagCompound tag ? ItemStack.loadItemStackFromNBT(tag) : null;
        } catch (NBTException e) {
            return null;
        }
    }

    /**
     * Name for a block with no item: its translation, else the owning mod's name, else its registry name.
     */
    public static String nameWithoutItem(Block block) {
        final String translated = translatedName(block);
        if (translated != null) return translated;
        final GameRegistry.UniqueIdentifier owner = GameRegistry.findUniqueIdentifierFor(block);
        final ModContainer mod = owner == null ? null : Loader.instance().getIndexedModList().get(owner.modId);
        return mod != null ? mod.getName() : Block.blockRegistry.getNameForObject(block);
    }

    @Override
    public @NotNull JsonElement serialize() {
        // Just the name when there's no damage, which older readers understand.
        if (damage == null) return new JsonPrimitive(registryName);
        final JsonObject obj = new JsonObject();
        obj.addProperty("name", registryName);
        obj.addProperty("damage", damage);
        return obj;
    }

    @Override
    public void deserialize(@NotNull JsonElement jsonElement) {
        if (jsonElement.isJsonObject()) {
            final JsonObject obj = jsonElement.getAsJsonObject();
            this.registryName = obj.get("name").getAsString();
            this.damage = obj.has("damage") ? obj.get("damage").getAsInt() : null;
        } else {
            this.registryName = jsonElement.getAsString();
            this.damage = null;
        }
        if (registryName.isEmpty() || Block.getBlockFromName(registryName) == null) {
            throw new JsonParseException("Failed to deserialize block from name: " + registryName + ".");
        }
    }

}
