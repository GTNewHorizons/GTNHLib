package com.gtnewhorizon.gtnhlib.chat.customcomponents;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;

import com.gtnewhorizon.gtnhlib.chat.AbstractChatComponentCustom;

import cpw.mods.fml.common.network.ByteBufUtils;

/** Chat component that resolves an {@link ItemStack} display name client-side; callers add brackets themselves. */
public class ChatComponentItemName extends AbstractChatComponentBuffer<ChatComponentItemName> {

    public ItemStack stack = null;

    public ChatComponentItemName() {}

    public ChatComponentItemName(ItemStack stack) {
        this.stack = stack;
    }

    @Override
    public String getID() {
        return "gtnhlib:ChatComponentItemName";
    }

    @Override
    protected AbstractChatComponentCustom copySelf() {
        return new ChatComponentItemName(stack == null ? null : stack.copy());
    }

    @Override
    public String getUnformattedTextForChat() {
        if (stack == null) return "";
        try {
            return stack.getDisplayName();
        } catch (Exception e) {
            // Some items fail for an unknown damage value
            return String.valueOf(Item.itemRegistry.getNameForObject(stack.getItem()));
        }
    }

    @Override
    public void encode(PacketBuffer buf) {
        ByteBufUtils.writeItemStack(buf, this.stack);
    }

    @Override
    public void decode(PacketBuffer buf) {
        this.stack = ByteBufUtils.readItemStack(buf);
    }
}
