package data_access.social;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.json.JSONObject;

import use_case.direct_messages.MessageDataAccessInterface;
import use_case.direct_messages.MessageItem;

/** Reads and appends private messages in commit order within a mutual match. */
public final class MessageStore implements MessageDataAccessInterface {
    private static final String MATCHES = "matches";
    private static final String MESSAGES = "messages";
    private final SocialTransactions transactions;

    public MessageStore(SocialTransactions transactions) {
        this.transactions = transactions;
    }

    @Override
    public Map<String, String> contacts(String actor) {
        return transactions.transact(false, rows -> {
            final Map<String, String> result = new LinkedHashMap<>();
            rows.entries(MATCHES, actor).entrySet().stream()
                    .sorted(Map.Entry.<String, String>comparingByValue(Comparator.comparing(Instant::parse))
                            .reversed().thenComparing(Map.Entry::getKey))
                    .forEach(entry -> result.put(entry.getKey(), rows.name(entry.getKey())));
            return result;
        });
    }

    @Override
    public List<String> history(String actor, String peer) {
        return transactions.transact(false, rows -> formatHistory(rows, actor, peer));
    }

    private static List<String> formatHistory(SocialRows rows, String actor, String peer) {
        final String name = rows.name(peer);
        final List<String> formatted = new ArrayList<>();
        for (MessageItem line : lines(rows, actor, peer)) {
            String sender = name;
            if (line.isOutgoing()) {
                sender = "You";
            }
            formatted.add(sender + ": " + line.getText());
        }
        return formatted;
    }

    @Override
    public List<MessageItem> lines(String actor, String peer) {
        return transactions.transact(false, rows -> lines(rows, actor, peer));
    }

    private static List<MessageItem> lines(SocialRows rows, String actor, String peer) {
        final String thread = authorizedThread(rows, actor, peer);
        final List<MessageItem> result = new ArrayList<>();
        rows.entries(MESSAGES, thread).entrySet().stream()
                .sorted(Comparator.comparingInt(entry -> Integer.parseInt(entry.getKey())))
                .forEach(entry -> result.add(decode(actor, entry.getValue())));
        return result;
    }

    private static MessageItem decode(String actor, String json) {
        final JSONObject message = new JSONObject(json);
        return new MessageItem(actor.equals(message.getString("from")), message.getString("text"),
                Instant.parse(message.getString("at")));
    }

    @Override
    public Map<String, String> previews(String actor) {
        return transactions.transact(false, rows -> previews(rows, actor));
    }

    private static Map<String, String> previews(SocialRows rows, String actor) {
        final Map<String, String> result = new LinkedHashMap<>();
        for (String peer : rows.entries(MATCHES, actor).keySet()) {
            final String thread = threadKey(actor, peer);
            final int last = rows.count(MESSAGES, thread) - 1;
            if (last >= 0) {
                final MessageItem item = decode(actor, rows.entry(MESSAGES, thread, Integer.toString(last)));
                String prefix = "";
                if (item.isOutgoing()) {
                    prefix = "You: ";
                }
                result.put(peer, prefix + item.getText());
            }
        }
        return result;
    }

    @Override
    public void append(String actor, String peer, String text, Instant time) {
        transactions.transact(true, rows -> append(rows, actor, peer, text, time));
    }

    private static Void append(SocialRows rows, String actor, String peer, String text, Instant time) {
        final String thread = authorizedThread(rows, actor, peer);
        if (!CardStore.matching(rows, actor) || !CardStore.matching(rows, peer)) {
            throw new IllegalArgumentException("Messaging is paused for this match.");
        }
        final int sequence = rows.count(MESSAGES, thread);
        final JSONObject message = new JSONObject().put("from", actor).put("text", text).put("at", time.toString());
        rows.put(MESSAGES, thread, Integer.toString(sequence), message.toString());
        rows.put(MATCHES, actor, peer, time.toString());
        rows.put(MATCHES, peer, actor, time.toString());
        return null;
    }

    private static String authorizedThread(SocialRows rows, String actor, String peer) {
        if (rows.entry(MATCHES, actor, peer) == null) {
            throw new IllegalArgumentException("A mutual match is required for this conversation.");
        }
        return threadKey(actor, peer);
    }

    private static String threadKey(String actor, String peer) {
        String first = actor;
        String second = peer;
        if (actor.compareTo(peer) > 0) {
            first = peer;
            second = actor;
        }
        return first.length() + ":" + first + second;
    }
}
