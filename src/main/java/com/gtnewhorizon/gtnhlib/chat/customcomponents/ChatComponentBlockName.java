package com.gtnewhorizon.gtnhlib.chat.customcomponents;

import java.util.Objects;

import net.minecraft.block.Block;
import net.minecraft.event.HoverEvent;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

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
 * through {@link Item#getItemStackDisplayName}. An item hover on its style supplies the stack for NBT based names.
 * Blocks with no item use {@link #nameWithoutItem}.
 * <p>
 * Meta is world metadata. It goes through {@link Block#damageDropped} first, so rotation bits (sideways logs) don't
 * pick the wrong name.
 */
public class ChatComponentBlockName extends AbstractChatComponentCustom {

    /**
     * Registry name of the block. Never {@code null}; an empty string means there is no block to display.
     */
    private String registryName = "";
    private int meta;

    // Chat draws every line every frame, and reading the hover's NBT each time adds up.
    private String cachedText;
    private String cachedLanguage;

    public ChatComponentBlockName() {}

    public ChatComponentBlockName(@NotNull Block block) {
        this(block, 0);
    }

    public ChatComponentBlockName(@NotNull Block block, int meta) {
        this(Block.blockRegistry.getNameForObject(Objects.requireNonNull(block, "block")), meta);
    }

    protected ChatComponentBlockName(@NotNull String registryName) {
        this(registryName, 0);
    }

    protected ChatComponentBlockName(@NotNull String registryName, int meta) {
        this.registryName = Objects.requireNonNull(registryName, "registryName");
        this.meta = meta;
    }

    @Override
    public String getID() {
        return "gtnhlib:ChatComponentBlockName";
    }

    @Override
    protected AbstractChatComponentCustom copySelf() {
        // The registry name is immutable, so the copy can safely share it.
        return new ChatComponentBlockName(registryName, meta);
    }

    @Override
    public String getUnformattedTextForChat() {
        final String language = StatCollector.translateToLocal("language.code");
        if (cachedText == null || !language.equals(cachedLanguage)) {
            cachedText = name();
            cachedLanguage = language;
        }
        return cachedText;
    }

    private String name() {
        final Block block = Block.getBlockFromName(registryName);
        if (block == null)
            return StatCollector.translateToLocalFormatted("gtnhlib.chat.comp.block.error", registryName);
        if (block == Blocks.air) return StatCollector.translateToLocal("gtnhlib.chat.comp.block.air");
        try {
            final Item item = Item.getItemFromBlock(block);
            if (item != null) {
                try {
                    ItemStack stack = hoverStack();
                    if (stack == null) stack = new ItemStack(item, 1, block.damageDropped(meta));
                    return EnumChatFormatting.getTextWithoutFormattingCodes(stack.getDisplayName());
                } catch (Exception e) {
                    // Some items throw for a damage they don't expect. The block's own name still works.
                }
            }
            return EnumChatFormatting.getTextWithoutFormattingCodes(nameWithoutItem(block));
        } catch (Exception e) {
            return StatCollector.translateToLocalFormatted("gtnhlib.chat.comp.block.error", registryName + ":" + meta);
        }
    }

    /** The stack in an item hover on this component, null if there isn't one. */
    private @Nullable ItemStack hoverStack() {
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
        final String translated = block.getLocalizedName();
        if (!translated.equals(block.getUnlocalizedName() + ".name")) return translated;
        final GameRegistry.UniqueIdentifier owner = GameRegistry.findUniqueIdentifierFor(block);
        final ModContainer mod = owner == null ? null : Loader.instance().getIndexedModList().get(owner.modId);
        return mod != null ? mod.getName() : Block.blockRegistry.getNameForObject(block);
    }

    @Override
    public @NotNull JsonElement serialize() {
        // Name only when meta is 0, which older readers understand.
        if (meta == 0) return new JsonPrimitive(registryName);
        final JsonObject obj = new JsonObject();
        obj.addProperty("name", registryName);
        obj.addProperty("meta", meta);
        return obj;
    }

    @Override
    public void deserialize(@NotNull JsonElement jsonElement) {
        if (jsonElement.isJsonObject()) {
            final JsonObject obj = jsonElement.getAsJsonObject();
            this.registryName = obj.get("name").getAsString();
            this.meta = obj.has("meta") ? obj.get("meta").getAsInt() : 0;
        } else {
            this.registryName = jsonElement.getAsString();
            this.meta = 0;
        }
        if (registryName.isEmpty() || Block.getBlockFromName(registryName) == null) {
            throw new JsonParseException("Failed to deserialize block from name: " + registryName + ".");
        }
    }

}
