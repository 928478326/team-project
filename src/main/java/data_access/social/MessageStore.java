package data_access.social;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.json.JSONObject;

import use_case.direct_messages.MessageDataAccessInterface;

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
        return transactions.transact(false, rows -> history(rows, actor, peer));
    }

    private static List<String> history(SocialRows rows, String actor, String peer) {
        final String thread = authorizedThread(rows, actor, peer);
        final List<String> messages = new ArrayList<>();
        final String peerName = rows.name(peer);
        rows.entries(MESSAGES, thread).entrySet().stream()
                .sorted(Comparator.comparingInt(entry -> Integer.parseInt(entry.getKey())))
                .forEach(entry -> {
                    final JSONObject message = new JSONObject(entry.getValue());
                    String sender = "You";
                    if (!actor.equals(message.getString("from"))) {
                        sender = peerName;
                    }
                    messages.add(sender + ": " + message.getString("text"));
                });
        return messages;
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
        final int sequence = rows.entries(MESSAGES, thread).size();
        final JSONObject message = new JSONObject().put("from", actor).put("text", text).put("at", time.toString());
        rows.put(MESSAGES, thread, Integer.toString(sequence), message.toString());
        rows.put(MATCHES, actor, peer, time.toString());
        rows.put(MATCHES, peer, actor, time.toString());
        return null;
    }

    private static String authorizedThread(SocialRows rows, String actor, String peer) {
        if (!rows.entries(MATCHES, actor).containsKey(peer)) {
            throw new IllegalArgumentException("A mutual match is required for this conversation.");
        }
        String first = actor;
        String second = peer;
        if (actor.compareTo(peer) > 0) {
            first = peer;
            second = actor;
        }
        return first.length() + ":" + first + second;
    }
}
