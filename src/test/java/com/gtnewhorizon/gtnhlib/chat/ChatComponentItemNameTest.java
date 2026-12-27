package com.gtnewhorizon.gtnhlib.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;

import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentItemName;

class ChatComponentItemNameTest {

    @Test
    void returnsOnlyNameWithoutBrackets() {
        Item item = new Item() {

            @Override
            public String getItemStackDisplayName(ItemStack stack) {
                return "Test Item";
            }
        };
        ItemStack stack = new ItemStack(item, 1);

        ChatComponentItemName component = new ChatComponentItemName(stack);
        assertEquals(
                "Test Item",
                component.getUnformattedTextForChat(),
                "Component must return only the name, no brackets");
    }
}
