package com.gtnewhorizon.gtnhlib.chat.customcomponents;

import net.minecraft.util.ChatStyle;

import com.gtnewhorizon.gtnhlib.chat.ClientClickEvent;

import cpw.mods.fml.common.FMLCommonHandler;

/**
 * A chat component that runs {@link #onClicked()} on the client when clicked, instead of sending a command. Works
 * however old the message is, and nothing is kept on the server.
 * <p>
 * Chat rebuilds each line from new components that keep the style but not the class, so the click is stored in the
 * style as a {@link ClientClickEvent}. It's only added on the client.
 */
public abstract class AbstractClickableChatComponent<T extends AbstractClickableChatComponent<T>>
        extends AbstractChatComponentBuffer<T> {

    /** Runs on the client thread when clicked in chat. Client code only. */
    protected abstract void onClicked();

    @Override
    public ChatStyle getChatStyle() {
        final ChatStyle style = super.getChatStyle();
        // Per thread, so false on the singleplayer server thread too.
        if (!(style.getChatClickEvent() instanceof ClientClickEvent)
                && FMLCommonHandler.instance().getEffectiveSide().isClient()) {
            style.setChatClickEvent(new ClientClickEvent(this::onClicked));
        }
        return style;
    }
}
