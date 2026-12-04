package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import entity.ActivityEvidence.Kind;

class ActivityEvidenceTest {
    private static final Instant NOW = Instant.parse("2026-11-24T18:00:00Z");

    @Test
    void eventIdsKeepTheirCaseAndCommunityIdsUseCanonicalLowercase() {
        final ActivityEvidence joined = new ActivityEvidence(Kind.JOIN, " E-125 ", "  Sports ", NOW);
        assertEquals(Kind.JOIN, joined.getKind());
        assertEquals("E-125", joined.getSubjectId());
        assertEquals("sports", joined.getCommunityId());
        assertEquals(NOW, joined.getOccurredAt());
        final ActivityEvidence browsed = new ActivityEvidence(Kind.COMMUNITY_VIEW, " SPORTS ", "Sports", NOW);
        assertEquals("sports", browsed.getSubjectId());
        assertEquals("sports", browsed.getCommunityId());
    }

    @Test
    void observationUsesTheTorontoDateAtQualification() {
        final ActivityEvidence beforeMidnight = new ActivityEvidence(Kind.EVENT_VIEW, "e", "sports",
                Instant.parse("2026-11-25T04:59:59Z"));
        final ActivityEvidence atMidnight = new ActivityEvidence(Kind.EVENT_VIEW, "e", "sports",
                Instant.parse("2026-11-25T05:00:00Z"));
        assertEquals(LocalDate.of(2026, 11, 24), beforeMidnight.getTorontoDate());
        assertEquals(LocalDate.of(2026, 11, 25), atMidnight.getTorontoDate());
    }

    @Test
    void rejectsMissingFieldsAndConflictingCommunityIds() {
        assertThrows(IllegalArgumentException.class, () -> new ActivityEvidence(Kind.MET, " ", "study", NOW));
        assertThrows(IllegalArgumentException.class, () -> new ActivityEvidence(Kind.MET, "e", null, NOW));
        assertThrows(IllegalArgumentException.class,
                () -> new ActivityEvidence(Kind.COMMUNITY_VIEW, "study", "food", NOW));
        assertThrows(NullPointerException.class, () -> new ActivityEvidence(null, "e", "food", NOW));
        assertThrows(NullPointerException.class, () -> new ActivityEvidence(Kind.JOIN, "e", "food", null));
    }
}
