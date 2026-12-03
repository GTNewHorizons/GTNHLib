package com.gtnewhorizon.gtnhlib.chat.customcomponents;

import net.minecraft.util.ChatStyle;
import net.minecraft.util.IChatComponent;

import com.gtnewhorizon.gtnhlib.chat.ClientClickEvent;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.relauncher.FMLLaunchHandler;
import cpw.mods.fml.relauncher.Side;

/**
 * A chat component that runs {@link #onClicked()} on the client when clicked, instead of sending a command. Works
 * however old the message is, and nothing is kept on the server.
 * <p>
 * Chat rebuilds each line from new components that keep the style but not the class, so the click is stored in the
 * style as a {@link ClientClickEvent}. A dedicated server never adds it.
 */
public abstract class AbstractClickableChatComponent<T extends AbstractClickableChatComponent<T>>
        extends AbstractChatComponentBuffer<T> {

    private final ClientClickEvent click = new ClientClickEvent(this::onClicked);

    /** Runs on the client thread when clicked in chat. Client code only. */
    protected abstract void onClicked();

    /** Keeps a copy, since the click goes in the style and callers often share one between components. */
    @Override
    public IChatComponent setChatStyle(ChatStyle style) {
        return super.setChatStyle(style == null ? null : style.createShallowCopy());
    }

    @Override
    public ChatStyle getChatStyle() {
        final ChatStyle style = super.getChatStyle();
        // Compares with our own event, since a parent's or a copied style's would run the wrong onClicked().
        if (style.getChatClickEvent() != click && isClient()) style.setChatClickEvent(click);
        return style;
    }

    /**
     * Needs both. The effective side is only the server's on its main thread, and packets are written on a network one.
     * The launch side is always the client's in singleplayer, even on the server thread.
     */
    private static boolean isClient() {
        return FMLLaunchHandler.side() != Side.SERVER && FMLCommonHandler.instance().getEffectiveSide().isClient();
    }
}
