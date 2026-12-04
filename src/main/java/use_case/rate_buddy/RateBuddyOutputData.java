package use_case.rate_buddy;

import entity.MeetupFeedback;

/**
 * Immutable output data for a saved buddy rating.
 */
public final class RateBuddyOutputData {

    private final String rateeId;
    private final String eventId;
    private final MeetupFeedback feedback;
    private final String message;

    public RateBuddyOutputData(
            String rateeId, String eventId, int score, boolean wouldMeetAgain, String message) {
        this(rateeId, eventId, MeetupFeedback.legacy(score, wouldMeetAgain, ""), message);
    }

    RateBuddyOutputData(String rateeId, String eventId, MeetupFeedback feedback, String message) {
        this.rateeId = rateeId;
        this.eventId = eventId;
        this.feedback = feedback;
        this.message = message;
    }

    public String getRateeId() {
        return rateeId;
    }

    public String getEventId() {
        return eventId;
    }

    public int getScore() {
        return feedback.getScore();
    }

    public boolean isWouldMeetAgain() {
        return feedback.getMeetAgain() == MeetupFeedback.MeetAgain.YES;
    }

    public String getMeetAgain() {
        return feedback.getMeetAgain().name();
    }

    public String getMessage() {
        return message;
    }
}
