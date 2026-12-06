package use_case.rate_buddy;

import java.util.Objects;

import entity.MeetupFeedback;

/** Identifies the meetup and carries the student's answers into the use case. */
public final class RateBuddyInputData {
    private final String raterId;
    private final String rateeId;
    private final String eventId;
    private final Answers answers;
    private final boolean legacy;

    public RateBuddyInputData(String raterId, String rateeId, String eventId, int score,
            boolean wouldMeetAgain, String comment) {
        this(raterId, rateeId, eventId, new Answers(true, score, legacyAnswer(wouldMeetAgain), "", "", comment), true);
    }

    public RateBuddyInputData(String raterId, String rateeId, String eventId, Answers answers) {
        this(raterId, rateeId, eventId, answers, false);
    }

    private RateBuddyInputData(String raterId, String rateeId, String eventId, Answers answers, boolean legacy) {
        this.raterId = Objects.toString(raterId, "").trim();
        this.rateeId = Objects.toString(rateeId, "").trim();
        this.eventId = Objects.toString(eventId, "").trim();
        this.answers = Objects.requireNonNull(answers);
        this.legacy = legacy;
    }

    private static String legacyAnswer(boolean wouldMeetAgain) {
        String choice = "UNANSWERED";
        if (wouldMeetAgain) {
            choice = "YES";
        }
        return choice;
    }

    public String getRaterId() {
        return raterId;
    }

    public String getRateeId() {
        return rateeId;
    }

    public String getEventId() {
        return eventId;
    }

    public int getScore() {
        return answers.score;
    }

    public boolean isWouldMeetAgain() {
        return "YES".equals(answers.meetAgain);
    }

    public String getComment() {
        return Objects.toString(answers.comment, "");
    }

    MeetupFeedback feedback() {
        final MeetupFeedback result;
        if (legacy) {
            result = MeetupFeedback.legacy(getScore(), isWouldMeetAgain(), getComment());
        }
        else if (answers.met) {
            result = MeetupFeedback.met(answers.score, choice(MeetupFeedback.MeetAgain.class, answers.meetAgain),
                    choice(MeetupFeedback.Focus.class, answers.focus), answers.otherFocus, answers.comment);
        }
        else {
            result = MeetupFeedback.notMet();
        }
        return result;
    }

    private static <E extends Enum<E>> E choice(Class<E> type, String key) {
        E answer = null;
        for (E value : type.getEnumConstants()) {
            if (value.name().equals(key)) {
                answer = value;
                break;
            }
        }
        return answer;
    }

    /** Raw, immutable answers. Validation is performed when the interactor executes. */
    public static final class Answers {
        private final boolean met;
        private final int score;
        private final String meetAgain;
        private final String focus;
        private final String otherFocus;
        private final String comment;

        public Answers(boolean met, int score, String meetAgain, String focus, String otherFocus, String comment) {
            this.met = met;
            this.score = score;
            this.meetAgain = meetAgain;
            this.focus = focus;
            this.otherFocus = otherFocus;
            this.comment = comment;
        }
    }
}
