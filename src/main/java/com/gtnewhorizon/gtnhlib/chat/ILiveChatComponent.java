package com.gtnewhorizon.gtnhlib.chat;

/**
 * A chat component whose text changes after it's been sent, like a countdown. Works on its own, as a sibling or as a
 * translation argument.
 * <p>
 * Chat turns a message into plain text when it arrives, so without this the text never changes. GTNHLib's chat mixin
 * wraps the message again when this says it's due. It's only asked on the client, when the message arrives and then
 * while it's on screen or the newest one.
 */
public interface ILiveChatComponent {

    /**
     * How long until the text next changes, in milliseconds. {@link Long#MAX_VALUE} if it never will. Checked once a
     * tick at most, so anything under 50 means every tick. Each change wraps the whole message again, so don't ask for
     * more than the text needs.
     */
    long millisUntilChange();
}
