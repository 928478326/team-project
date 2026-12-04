package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import entity.MeetupFeedback.Focus;
import entity.MeetupFeedback.MeetAgain;

class MeetupFeedbackTest {
    @Test
    void uncheckedLegacyAnswerRemainsUnknownAndKeepsTheOriginalReview() {
        final MeetupFeedback review = MeetupFeedback.legacy(5, false, " venue ");
        assertEquals(MeetAgain.UNANSWERED, review.getMeetAgain());
        assertEquals("venue", review.getComment());
        assertNull(review.getFocus());
        assertEquals(MeetAgain.YES, MeetupFeedback.legacy(1, true, "").getMeetAgain());
    }

    @Test
    void missedMeetupHasNoOpinionOrMatchingSignal() {
        final MeetupFeedback missed = MeetupFeedback.notMet();
        assertFalse(missed.hasMet());
        assertEquals(0, missed.getScore());
        assertEquals(MeetAgain.UNANSWERED, missed.getMeetAgain());
        assertNull(missed.getFocus());
        assertEquals("", missed.getOtherFocus());
    }

    @Test
    void otherFocusRequiresBoundedTextAndTheReunionAnswerIsExplicit() {
        assertThrows(IllegalArgumentException.class, () -> MeetupFeedback.met(3, null, Focus.INTERESTS, "", ""));
        assertThrows(IllegalArgumentException.class, () -> {
            MeetupFeedback.met(3, MeetAgain.UNANSWERED, Focus.INTERESTS, "", "");
        });
        assertThrows(IllegalArgumentException.class, () -> MeetupFeedback.met(3, MeetAgain.NO, null, "", ""));
        assertThrows(IllegalArgumentException.class, () -> MeetupFeedback.met(3, MeetAgain.NO, Focus.OTHER, " ", ""));
        assertThrows(IllegalArgumentException.class, () -> {
            MeetupFeedback.met(3, MeetAgain.NO, Focus.OTHER, "x".repeat(121), "");
        });
        final MeetupFeedback submitted = MeetupFeedback.met(3, MeetAgain.UNSURE, Focus.OTHER, " language ", null);
        assertEquals("language", submitted.getOtherFocus());
        assertEquals(MeetAgain.UNSURE, submitted.getMeetAgain());
    }
}
