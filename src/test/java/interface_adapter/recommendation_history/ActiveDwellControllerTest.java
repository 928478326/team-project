package interface_adapter.recommendation_history;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import use_case.recommendation_history.QualifiedViewInputBoundary;

class ActiveDwellControllerTest {
    private final List<String> recorded = new ArrayList<>();
    private final List<Instant> recordedTimes = new ArrayList<>();
    private Instant now = Instant.parse("2026-12-01T23:59:59Z");
    private int failuresRemaining;
    private int attempts;
    private boolean removed;
    private final QualifiedViewInputBoundary history = new QualifiedViewInputBoundary() {
        @Override
        public Runnable eventVisit(String actor, String eventId, String communityId) {
            return visit(String.join("/", actor, eventId, communityId));
        }

        @Override
        public Runnable communityVisit(String actor, String communityId) {
            return visit(String.join("/", actor, communityId));
        }
    };
    private long elapsedNanos;
    private final ActiveDwellController tracker = new ActiveDwellController(history, () -> elapsedNanos);

    @BeforeEach
    void signInAndFocusWindow() {
        tracker.setActor("alex");
        tracker.setForeground(true);
    }

    @Test
    void eventQualifiesOnceAtExactlyTenSecondsOfSelectedActiveTime() {
        interactFor(20);
        tracker.openEvent("hike", "outdoors");
        interactFor(9);
        tickMillis(999);
        assertEquals(List.of(), recorded);
        tickMillis(1);
        interactFor(20);
        assertEquals(List.of("alex/hike/outdoors"), recorded);
    }

    @Test
    void readingCommunityDetailsForTenSecondsQualifies() {
        tracker.openCommunity("music");
        tickSeconds(9);
        assertEquals(List.of(), recorded);
        tickSeconds(1);
        tickSeconds(60);
        assertEquals(List.of("alex/music"), recorded);
    }

    @Test
    void blurAndBackgroundActivityGiveNoCreditUntilForegroundInteractionResumes() {
        tracker.openCommunity("music");
        interactFor(4);
        tracker.setForeground(false);
        interactFor(30);
        tracker.setForeground(true);
        tickSeconds(20);
        assertEquals(List.of(), recorded);
        interactFor(5);
        assertEquals(List.of(), recorded);
        interactFor(1);
        assertEquals(List.of("alex/music"), recorded);
    }

    @Test
    void accountSwitchAndLogoutDiscardTheVisitEvenIfTheOldAccountReturns() {
        tracker.openEvent("hike", "outdoors");
        interactFor(9);
        tracker.setActor("bailey");
        interactFor(10);
        tracker.openCommunity("music");
        interactFor(9);
        tracker.setActor(null);
        tracker.openCommunity("arts");
        interactFor(12);
        tracker.setActor("alex");
        interactFor(12);
        assertEquals(List.of(), recorded);
        tracker.openCommunity("science");
        interactFor(10);
        assertEquals(List.of("alex/science"), recorded);
    }

    @Test
    void replacingOrClosingSelectionStartsTheNextVisitFromZero() {
        tracker.openEvent("hike", "outdoors");
        interactFor(9);
        tracker.openCommunity("arts");
        interactFor(9);
        tracker.closeSelection();
        interactFor(30);
        assertEquals(List.of(), recorded);
        tracker.openEvent("hike", "outdoors");
        interactFor(10);
        tracker.closeSelection();
        tracker.openEvent("hike", "outdoors");
        interactFor(10);
        assertEquals(List.of("alex/hike/outdoors", "alex/hike/outdoors"), recorded);
    }

    @Test
    void closingAccountsForTheFinalFractionOfActiveTime() {
        tracker.openCommunity("arts");
        interactFor(9);
        elapsedNanos += TimeUnit.SECONDS.toNanos(1);
        tracker.closeSelection();
        assertEquals(List.of("alex/arts"), recorded);
    }

    @Test
    void suspendedTimerDiscardsUnobservedTime() {
        tracker.openCommunity("music");
        interactFor(8);
        tickMillis(TimeUnit.HOURS.toMillis(8));
        tickSeconds(3);
        assertEquals(List.of(), recorded);
        tracker.userActivity();
        tickSeconds(2);
        assertEquals(List.of("alex/music"), recorded);
    }

    @Test
    void aBackwardTickPausesCreditUntilRealInput() {
        tracker.openCommunity("music");
        interactFor(8);
        tickMillis(-TimeUnit.HOURS.toMillis(24));
        tickSeconds(4);
        assertEquals(List.of(), recorded);
        interactFor(2);
        assertEquals(List.of("alex/music"), recorded);
    }

    @Test
    void queuedHeartbeatsAfterShortStallsCannotAccumulateDwell() {
        tracker.openCommunity("music");
        interactFor(8);
        tickMillis(3000);
        tracker.heartbeat();
        tracker.heartbeat();
        tickSeconds(6);
        assertEquals(List.of(), recorded);
        interactFor(2);
        assertEquals(List.of("alex/music"), recorded);
    }

    @Test
    void backgroundOpeningIsIgnoredAndRepeatedForegroundNotificationsPreserveProgress() {
        tracker.setForeground(false);
        tracker.openEvent("hike", "outdoors");
        tracker.setForeground(true);
        interactFor(10);
        assertEquals(List.of(), recorded);
        tracker.openCommunity("music");
        interactFor(5);
        tracker.setActor("alex");
        tracker.setForeground(true);
        interactFor(5);
        assertEquals(List.of("alex/music"), recorded);
    }

    @Test
    void transientFailureDuringNavigationRetriesTheOriginalVisitAfterMidnight() {
        failuresRemaining = 1;
        tracker.openEvent("hike", "outdoors");
        tickSeconds(9);
        elapsedNanos += TimeUnit.SECONDS.toNanos(1);
        final Instant qualifiedAt = now;
        tracker.openCommunity("music");
        now = now.plusSeconds(2);
        tracker.userActivity();
        assertEquals(1, attempts);
        tracker.heartbeat();
        assertEquals(List.of("alex/hike/outdoors"), recorded);
        assertEquals(List.of(qualifiedAt), recordedTimes);
        tickSeconds(10);
        assertEquals(List.of("alex/hike/outdoors", "alex/music"), recorded);
    }

    @Test
    void persistentStorageFailureStopsAfterOneRetry() {
        failuresRemaining = 5;
        tracker.openCommunity("music");
        tickSeconds(10);
        assertEquals(1, attempts);
        tickSeconds(60);
        assertEquals(2, attempts);
        assertEquals(List.of(), recorded);
    }

    @Test
    void signingOutDropsAnyPendingRetryPermanently() {
        failuresRemaining = 1;
        tracker.openCommunity("music");
        tickSeconds(10);
        tracker.setActor(null);
        tracker.setActor("bailey");
        tracker.setActor("alex");
        tickSeconds(60);
        assertEquals(1, attempts);
        assertEquals(List.of(), recorded);
    }

    @Test
    void removedTargetOnFocusLossDoesNotRetryOrLeaveWindowActive() {
        removed = true;
        tracker.openCommunity("music");
        tickSeconds(9);
        elapsedNanos += TimeUnit.SECONDS.toNanos(1);
        tracker.setForeground(false);
        removed = false;
        tracker.openCommunity("science");
        interactFor(12);
        assertEquals(1, attempts);
        assertEquals(List.of(), recorded);
        tracker.setForeground(true);
        tracker.openCommunity("arts");
        tickSeconds(10);
        assertEquals(List.of("alex/arts"), recorded);
    }

    private Runnable visit(String target) {
        final Instant timestamp = now;
        return () -> writeVisit(target, timestamp);
    }

    private void writeVisit(String target, Instant timestamp) {
        attempts++;
        if (removed) {
            throw new IllegalArgumentException("Selection removed");
        }
        if (failuresRemaining > 0) {
            failuresRemaining--;
            throw new IllegalStateException("Store unavailable");
        }
        recorded.add(target);
        recordedTimes.add(timestamp);
    }

    private void interactFor(int seconds) {
        for (int second = 0; second < seconds; second++) {
            tracker.userActivity();
            tickMillis(1000);
        }
    }

    private void tickSeconds(int seconds) {
        for (int second = 0; second < seconds; second++) {
            tickMillis(1000);
        }
    }

    private void tickMillis(long millis) {
        elapsedNanos += TimeUnit.MILLISECONDS.toNanos(millis);
        tracker.heartbeat();
    }
}
