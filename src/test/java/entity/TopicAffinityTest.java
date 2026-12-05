package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import entity.ActivityEvidence.Kind;

class TopicAffinityTest {
    private static final Instant NOW = Instant.parse("2026-11-24T18:00:00Z");
    private static final String SPORTS = "sports";
    private static final Set<String> SPORTS_TOPIC = Set.of(SPORTS);
    private static final double TOLERANCE = 1.0e-10;

    @Test
    void unknownAndUnrelatedTopicsKeepTheNeutralScore() {
        assertEquals(10, new TopicAffinity(List.of(), NOW).historyPoints(SPORTS_TOPIC));
        final TopicAffinity affinity = new TopicAffinity(List.of(item(Kind.MET, "e", "food", NOW)), NOW);
        assertEquals(10, affinity.historyPoints(SPORTS_TOPIC));
        assertEquals(10, affinity.historyPoints(Set.of()));
    }

    @Test
    void strongEvidenceUsesElapsedThirtyDayHalfLifeAndCountsCanonicalTopicsOnce() {
        final Instant earlier = NOW.minus(Duration.ofDays(30));
        final TopicAffinity affinity = new TopicAffinity(List.of(item(Kind.JOIN, "joined", SPORTS, earlier),
                item(Kind.MET, "met", "food", earlier)), NOW);
        assertEquals(16.0, affinity.historyPoints(Set.of(" SPORTS ", "Sports")), TOLERANCE);
        assertEquals(18.0, affinity.historyPoints(Set.of("Food", SPORTS)), TOLERANCE);
    }

    @Test
    void recordedStagesSupersedeAllEventViewsAndEarliestMetDoesNotRefresh() {
        final Instant monthAgo = NOW.minus(Duration.ofDays(30));
        final List<ActivityEvidence> history = List.of(item(Kind.EVENT_VIEW, "e", SPORTS, NOW),
                item(Kind.JOIN, "e", SPORTS, NOW), item(Kind.MET, "e", SPORTS, NOW),
                item(Kind.MET, "e", SPORTS, monthAgo), item(Kind.EVENT_VIEW, "e", SPORTS, monthAgo));
        final double expected = 10.0 + 25.0 / 3.5;
        final List<ActivityEvidence> reversed = new ArrayList<>(history);
        Collections.reverse(reversed);
        assertEquals(expected, new TopicAffinity(reversed, NOW).historyPoints(SPORTS_TOPIC), TOLERANCE);
        assertEquals(expected, new TopicAffinity(history, NOW).historyPoints(SPORTS_TOPIC), TOLERANCE);
        final TopicAffinity snapshot = new TopicAffinity(reversed, NOW);
        reversed.clear();
        assertEquals(expected, snapshot.historyPoints(SPORTS_TOPIC), TOLERANCE);
    }

    @Test
    void futureStagesDoNotEraseEarlierEvidenceAndFutureViewsEarnNothing() {
        final Instant later = NOW.plusNanos(1);
        final var affinity = new TopicAffinity(List.of(item(Kind.MET, "e", SPORTS, later),
                item(Kind.JOIN, "e", SPORTS, NOW), item(Kind.EVENT_VIEW, "e", SPORTS, NOW),
                item(Kind.EVENT_VIEW, "new", SPORTS, later)), NOW);
        assertEquals(17.5, affinity.historyPoints(SPORTS_TOPIC), TOLERANCE);
    }

    @Test
    void viewsHaveSevenDayHalfLifeAndSeparateSubjectNamespaces() {
        final Instant weekAgo = NOW.minus(Duration.ofDays(7));
        final var affinity = new TopicAffinity(List.of(item(Kind.EVENT_VIEW, SPORTS, SPORTS, weekAgo),
                item(Kind.COMMUNITY_VIEW, "Sports", SPORTS, weekAgo),
                item(Kind.EVENT_VIEW, "other", SPORTS, NOW)), NOW);
        assertEquals(10.5, affinity.historyPoints(SPORTS_TOPIC), TOLERANCE);
        final var joined = new TopicAffinity(List.of(item(Kind.COMMUNITY_VIEW, SPORTS, SPORTS, NOW),
                item(Kind.JOIN, SPORTS, SPORTS, NOW)), NOW);
        assertEquals(17.75, joined.historyPoints(SPORTS_TOPIC), TOLERANCE);
    }

    @Test
    void keepsEarliestQualifiedViewEachTorontoDayAcrossUtcAndLocalMidnight() {
        final Instant monday = Instant.parse("2026-06-01T23:45:00Z");
        final Instant sameTorontoDay = Instant.parse("2026-06-02T03:59:59Z");
        final Instant tuesday = Instant.parse("2026-06-02T04:00:00Z");
        final var affinity = new TopicAffinity(List.of(item(Kind.EVENT_VIEW, "x", SPORTS, tuesday),
                item(Kind.EVENT_VIEW, "x", SPORTS, sameTorontoDay), item(Kind.EVENT_VIEW, "x", SPORTS, monday),
                item(Kind.COMMUNITY_VIEW, "Sports", SPORTS, tuesday),
                item(Kind.COMMUNITY_VIEW, SPORTS, SPORTS, tuesday)), tuesday);
        final double mondayWeight = 0.25 * Math.pow(0.5, 4.25 / (24.0 * 7.0));
        assertEquals(10.5 + mondayWeight, affinity.historyPoints(SPORTS_TOPIC), TOLERANCE);
    }

    @Test
    void repeatedJoinUsesFirstTimestampAndDifferentCaseEventIdsAreIndependent() {
        final var affinity = new TopicAffinity(List.of(item(Kind.JOIN, " E ", SPORTS, NOW),
                item(Kind.JOIN, "E", SPORTS, NOW.minus(Duration.ofDays(30))),
                item(Kind.JOIN, "e", SPORTS, NOW)), NOW);
        assertEquals(10.0 + 45.0 / 5.5, affinity.historyPoints(SPORTS_TOPIC), TOLERANCE);
    }

    @Test
    void extensiveBrowsingAddsAtMostTwoAndCombinedEvidenceCannotExceedTwenty() {
        final List<ActivityEvidence> history = new ArrayList<>();
        for (int i = 0; i < 24; i++) {
            history.add(item(Kind.EVENT_VIEW, "view" + i, SPORTS, NOW));
        }
        assertEquals(12.0, new TopicAffinity(history, NOW).historyPoints(SPORTS_TOPIC));
        history.add(item(Kind.MET, "met", SPORTS, NOW));
        assertEquals(20.0, new TopicAffinity(history, NOW).historyPoints(SPORTS_TOPIC));
    }

    private static ActivityEvidence item(Kind kind, String subject, String community, Instant time) {
        return new ActivityEvidence(kind, subject, community, time);
    }
}
