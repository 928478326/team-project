package entity;

import java.time.Instant;

/** The structured discovery inputs from one actual meetup, excluding all free-text answers. */
public final class MeetupSignal {
    private final String raterId;
    private final String peerId;
    private final String eventId;
    private final Instant ratedAt;
    private final int score;
    private final MeetupFeedback.MeetAgain meetAgain;
    private final MeetupFeedback.Focus focus;

    public MeetupSignal(String raterId, String peerId, String eventId, Instant ratedAt, int score,
            MeetupFeedback.MeetAgain again, MeetupFeedback.Focus focus) {
        this.raterId = raterId;
        this.peerId = peerId;
        this.eventId = eventId;
        this.ratedAt = ratedAt;
        this.score = score;
        this.meetAgain = again;
        this.focus = focus;
    }

    public String getRaterId() {
        return raterId;
    }

    public String getPeerId() {
        return peerId;
    }

    public String getEventId() {
        return eventId;
    }

    public Instant getRatedAt() {
        return ratedAt;
    }

    public int getScore() {
        return score;
    }

    public MeetupFeedback.MeetAgain getMeetAgain() {
        return meetAgain;
    }

    public MeetupFeedback.Focus getFocus() {
        return focus;
    }
}
