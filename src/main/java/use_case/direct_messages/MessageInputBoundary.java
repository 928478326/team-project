package use_case.direct_messages;

import java.util.List;
import java.util.Map;

/** A student's inbox, ordered conversation history and message composer. */
public interface MessageInputBoundary {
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
     * Lists conversations visible to the signed-in participant.
     * @param actor signed-in student ID
     * @return match IDs and names
     */
    Map<String, String> inbox(String actor);

    /**
     * Reads the selected conversation in message order.
     * @param actor signed-in student ID
     * @param peer other student ID
     * @return messages in send order
     */
    List<String> thread(String actor, String peer);

    /**
     * Sends a text message to a mutual match.
     * @param actor signed-in student ID
     * @param peer other student ID
     * @param message composed message
     */
    void send(String actor, String peer, String message);
}
