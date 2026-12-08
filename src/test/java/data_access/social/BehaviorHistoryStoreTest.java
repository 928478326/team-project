package data_access.social;

import static data_access.social.BehaviorStoreFixture.ACTOR;
import static data_access.social.BehaviorStoreFixture.ENDS;
import static data_access.social.BehaviorStoreFixture.EVENT;
import static data_access.social.BehaviorStoreFixture.JOINED;
import static data_access.social.BehaviorStoreFixture.PEER;
import static data_access.social.BehaviorStoreFixture.START;
import static data_access.social.BehaviorStoreFixture.THIRD;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import entity.ActivityEvidence;
import entity.ActivityEvidence.Kind;
import entity.Community;

class BehaviorHistoryStoreTest {
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void joinsAndOwnLatestAttendanceYieldOneEventPerStudent(boolean sqlite, @TempDir Path folder) {
        final var fixture = new BehaviorStoreFixture(sqlite, folder.resolve("activities.db"));
        final var store = fixture.store();
        fixture.join(PEER);
        assertTrue(store.history(ACTOR, START).isEmpty());
        fixture.join(ACTOR);
        fixture.join(ACTOR);
        fixture.join(THIRD);
        assertTrue(store.history(ACTOR, JOINED.minusMillis(1)).isEmpty());
        assertEvidence(store.history(ACTOR, JOINED), Kind.JOIN, JOINED);

        final Instant survey = ENDS.plusSeconds(60);
        fixture.survey(PEER, ACTOR, true, ENDS);
        fixture.survey(ACTOR, PEER, true, survey);
        fixture.survey(ACTOR, THIRD, true, survey);
        assertEvidence(store.history(ACTOR, ENDS.minusMillis(1)), Kind.JOIN, JOINED);
        assertEvidence(store.history(ACTOR, survey.minusMillis(1)), Kind.JOIN, JOINED);
        assertEvidence(store.history(ACTOR, survey), Kind.MET, START);
        fixture.survey(ACTOR, PEER, false, survey.plusSeconds(1));
        assertEvidence(store.history(ACTOR, survey.plusSeconds(1)), Kind.MET, START);
        fixture.survey(ACTOR, THIRD, false, survey.plusSeconds(2));
        assertEvidence(store.history(ACTOR, survey.plusSeconds(2)), Kind.JOIN, JOINED);
        assertEvidence(store.history(PEER, survey.plusSeconds(2)), Kind.MET, START);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void legacyStarsOnlyBecomeAttendanceAfterAnExplicitSurvey(boolean sqlite, @TempDir Path folder) {
        final var fixture = new BehaviorStoreFixture(sqlite, folder.resolve("activities.db"));
        fixture.join(ACTOR);
        fixture.join(PEER);
        fixture.legacyRating(ACTOR, PEER, ENDS);
        assertEvidence(fixture.store().history(ACTOR, ENDS), Kind.JOIN, JOINED);
        final Instant correction = ENDS.plusSeconds(1);
        fixture.survey(ACTOR, PEER, true, correction);
        assertEvidence(fixture.store().history(ACTOR, correction), Kind.MET, START);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void fullInstantRangeIncludesAllOrNoExistingHistory(boolean sqlite, @TempDir Path folder) {
        final var fixture = new BehaviorStoreFixture(sqlite, folder.resolve("activities.db"));
        fixture.join(ACTOR);
        assertTrue(fixture.store().history(ACTOR, Instant.MIN).isEmpty());
        assertEvidence(fixture.store().history(ACTOR, Instant.MAX), Kind.JOIN, JOINED);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void sourceTimestampsUseTheExistingDatabaseMillisecondPrecision(boolean sqlite, @TempDir Path folder) {
        final var fixture = new BehaviorStoreFixture(sqlite, folder.resolve("activities.db"), START.plusNanos(55));
        fixture.join(ACTOR, JOINED.plusNanos(45));
        fixture.join(PEER);
        assertEvidence(fixture.store().history(ACTOR, JOINED), Kind.JOIN, JOINED);
        final Instant submitted = ENDS.plusSeconds(1);
        fixture.survey(ACTOR, PEER, true, submitted.plusNanos(65));
        assertEvidence(fixture.store().history(ACTOR, submitted.minusNanos(1)), Kind.JOIN, JOINED);
        assertEvidence(fixture.store().history(ACTOR, submitted), Kind.MET, START);
    }

    private static void assertEvidence(List<ActivityEvidence> evidence, Kind kind, Instant occurred) {
        assertEquals(1, evidence.size());
        final ActivityEvidence entry = evidence.get(0);
        assertEquals(kind, entry.getKind());
        assertEquals(EVENT, entry.getSubjectId());
        assertEquals(Community.STUDY_ID, entry.getCommunityId());
        assertEquals(occurred, entry.getOccurredAt());
    }
}
