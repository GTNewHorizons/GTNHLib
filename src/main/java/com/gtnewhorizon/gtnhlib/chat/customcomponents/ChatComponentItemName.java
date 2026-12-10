package com.gtnewhorizon.gtnhlib.chat.customcomponents;

import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;

import com.gtnewhorizon.gtnhlib.chat.AbstractChatComponentCustom;

import cpw.mods.fml.common.network.ByteBufUtils;

public class ChatComponentItemName extends AbstractChatComponentBuffer<ChatComponentItemName> {

    public ItemStack stack = null;

    private boolean wrapInBrackets = true;

    public ChatComponentItemName() {}

    public ChatComponentItemName(ItemStack stack) {
        this(stack, true);
    }

    /** Creates an item name component; pass false for wrapInBrackets to omit the surrounding square brackets. */
    public ChatComponentItemName(ItemStack stack, boolean wrapInBrackets) {
        this.stack = stack;
        this.wrapInBrackets = wrapInBrackets;
    }

    @Override
    public String getID() {
        return "gtnhlib:ChatComponentItemName";
    }

    @Override
    protected AbstractChatComponentCustom copySelf() {
        return new ChatComponentItemName(stack == null ? null : stack.copy(), wrapInBrackets);
    }

    @Override
    public String getUnformattedTextForChat() {
        if (stack == null) return "";
        // Wrap in brackets like vanilla func_151000_E(), but resolved client-side in the correct locale.
        return wrapInBrackets ? "[" + stack.getDisplayName() + "]" : stack.getDisplayName();
    }

    @Override
    public void encode(PacketBuffer buf) {
        ByteBufUtils.writeItemStack(buf, this.stack);
        // Only write the flag when it differs from the default, so old payloads without the flag stay readable.
        if (!wrapInBrackets) {
            buf.writeBoolean(false);
        }
    }

    @Override
    public void decode(PacketBuffer buf) {
        this.stack = ByteBufUtils.readItemStack(buf);
        // Old payloads have no flag byte after the stack; treat them as the bracketed default.
        wrapInBrackets = !buf.isReadable() || buf.readBoolean();
    }
}
