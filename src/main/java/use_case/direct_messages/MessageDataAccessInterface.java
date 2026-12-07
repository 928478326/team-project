package use_case.direct_messages;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/** Conversation storage with participant and mutual-match checks on every operation. */
public interface MessageDataAccessInterface {
    /**
     * Reads message bodies with their original direction and send time.
     * @param actor signed-in student ID
     * @param peer conversation partner
     * @return conversation in send order
     */
    List<MessageItem> lines(String actor, String peer);

    /**
     * Reads the most recent message preview for each match.
     * @param actor signed-in student ID
     * @return previews keyed by the conversation partner
     */
    Map<String, String> previews(String actor);

    /**
     * Lists mutual matches for the account.
     * @param actor signed-in student ID
     * @return match IDs and names
     */
    Map<String, String> contacts(String actor);

    /**
     * Loads messages for the specified pair.
     * @param actor signed-in student ID
     * @param peer other student ID
     * @return messages in send order
     */
    List<String> history(String actor, String peer);

    /**
     * Appends a private message to the thread.
     * @param actor signed-in student ID
     * @param peer other student ID
     * @param text message body
     * @param time time the message was sent
     */
    void append(String actor, String peer, String text, Instant time);
}
