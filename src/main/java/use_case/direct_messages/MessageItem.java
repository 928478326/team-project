package use_case.direct_messages;

import java.time.Instant;

/** A persisted message as seen by one participant. */
public final class MessageItem {
    private final boolean outgoing;
    private final String text;
    private final Instant time;

    public MessageItem(boolean outgoing, String text, Instant time) {
        this.outgoing = outgoing;
        this.text = text;
        this.time = time;
    }

    public boolean isOutgoing() {
        return outgoing;
    }

    public String getText() {
        return text;
    }

    public Instant getTime() {
        return time;
    }
}
