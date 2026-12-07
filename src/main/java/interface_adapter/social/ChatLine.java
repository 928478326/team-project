package interface_adapter.social;

import java.time.Instant;

import use_case.direct_messages.MessageItem;

/** Display data for a single bubble in the current participant's conversation. */
public final class ChatLine {
    private final MessageItem item;

    ChatLine(MessageItem item) {
        this.item = item;
    }

    public boolean isOutgoing() {
        return item.isOutgoing();
    }

    public String getText() {
        return item.getText();
    }

    public Instant getTime() {
        return item.getTime();
    }
}
