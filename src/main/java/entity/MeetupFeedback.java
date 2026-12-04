package entity;

import java.util.Objects;

/** One student's private answers about one buddy at one event. */
public final class MeetupFeedback {
    public static final int MAX_OTHER_LENGTH = 120;

    /** UNANSWERED is reserved for a missed meetup or an ambiguous legacy checkbox. */
    public enum MeetAgain {
        YES, UNSURE, NO, UNANSWERED
    }

    /** One priority to consider when matching this student next time. */
    public enum Focus {
        INTERESTS, MAJOR_OR_COURSES, AVAILABILITY, ACTIVITY_STYLE, OTHER, NO_PREFERENCE
    }

    private final int score;
    private final MeetAgain meetAgain;
    private final Focus focus;
    private final String otherFocus;
    private final String comment;

    private MeetupFeedback(int score, MeetAgain meetAgain, Focus focus, String otherFocus, String comment) {
        this.score = score;
        this.meetAgain = meetAgain;
        this.focus = focus;
        this.otherFocus = otherFocus;
        this.comment = comment;
    }

    /**
     * Records that the two students did not meet, without a rating or preferences.
     * @return their attendance response
     */
    public static MeetupFeedback notMet() {
        return new MeetupFeedback(0, MeetAgain.UNANSWERED, null, "", "");
    }

    /**
     * Builds a response to the three survey questions after a confirmed meetup.
     * @param score recommendation from 1 to 5
     * @param answer explicit preference for meeting this buddy again
     * @param focus matching priority, including no preference
     * @param otherFocus custom priority when Other was chosen
     * @param comment optional private note
     * @return validated answers
     * @throws IllegalArgumentException when a required answer is missing or invalid
     */
    public static MeetupFeedback met(int score, MeetAgain answer, Focus focus, String otherFocus, String comment) {
        if (answer == null || answer == MeetAgain.UNANSWERED) {
            throw new IllegalArgumentException("Choose whether you would meet again.");
        }
        if (focus == null) {
            throw new IllegalArgumentException("Choose a focus for your next match.");
        }
        String custom = "";
        if (focus == Focus.OTHER) {
            custom = Objects.toString(otherFocus, "").strip();
            if (custom.isEmpty() || custom.length() > MAX_OTHER_LENGTH) {
                throw new IllegalArgumentException("Describe Other in 1 to " + MAX_OTHER_LENGTH + " characters.");
            }
        }
        return rated(score, answer, focus, custom, comment);
    }

    /**
     * Reads a rating made before the survey asked for explicit meeting and matching preferences.
     * @param score original score
     * @param wouldMeetAgain original checkbox value
     * @param comment original note
     * @return the rating with an unknown preference if the box was unchecked
     */
    public static MeetupFeedback legacy(int score, boolean wouldMeetAgain, String comment) {
        MeetAgain answer = MeetAgain.UNANSWERED;
        if (wouldMeetAgain) {
            answer = MeetAgain.YES;
        }
        return rated(score, answer, null, "", comment);
    }

    private static MeetupFeedback rated(int score, MeetAgain answer, Focus focus, String other, String comment) {
        if (score < BuddyRating.MIN_SCORE || score > BuddyRating.MAX_SCORE) {
            throw new IllegalArgumentException("Rating score must be between 1 and 5.");
        }
        final String note = Objects.toString(comment, "").trim();
        if (note.length() > BuddyRating.MAX_COMMENT_LENGTH) {
            throw new IllegalArgumentException("Comment must not exceed " + BuddyRating.MAX_COMMENT_LENGTH
                    + " characters.");
        }
        return new MeetupFeedback(score, answer, focus, other, note);
    }

    /**
     * Indicates whether the student submitted feedback about an actual meetup.
     * @return true for a rated meetup
     */
    public boolean hasMet() {
        return score > 0;
    }

    public int getScore() {
        return score;
    }

    public MeetAgain getMeetAgain() {
        return meetAgain;
    }

    public Focus getFocus() {
        return focus;
    }

    public String getOtherFocus() {
        return otherFocus;
    }

    public String getComment() {
        return comment;
    }
}
