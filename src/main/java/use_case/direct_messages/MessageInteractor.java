package use_case.direct_messages;

import java.time.Clock;
import java.util.List;
import java.util.Map;

/** Provides private text conversations between two mutual matches. */
public final class MessageInteractor implements MessageInputBoundary {
    private static final int MAX_LENGTH = 2000;
    private final MessageDataAccessInterface store;
    private final Clock clock;

    public MessageInteractor(MessageDataAccessInterface store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    @Override
    public Map<String, String> inbox(String actor) {
        return store.contacts(actor);
    }

    @Override
    public List<String> thread(String actor, String peer) {
        return store.history(actor, peer);
    }

    @Override
    public List<MessageItem> lines(String actor, String peer) {
        return store.lines(actor, peer);
    }

    @Override
    public Map<String, String> previews(String actor) {
        return store.previews(actor);
    }

    @Override
    public void send(String actor, String peer, String message) {
        final String text = message.strip();
        if (text.isEmpty() || text.length() > MAX_LENGTH || actor.equals(peer)) {
            throw new IllegalArgumentException("Choose a match and enter a message of 1 to 2000 characters.");
        }
        store.append(actor, peer, text, clock.instant());
    }
}
