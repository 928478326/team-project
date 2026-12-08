package data_access.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import app.DataAccessBundle;
import app.InMemoryDataAccessBundle;
import app.SqliteDataAccessBundle;
import entity.CommonUserFactory;
import entity.Community;
import entity.Event;
import interface_adapter.buddy_rating.BuddyRatingViewModel;
import interface_adapter.buddy_rating.RateBuddyPresenter;
import interface_adapter.community.CommunityEventsViewModel;
import interface_adapter.community.JoinEventPresenter;
import use_case.join_event.JoinEventInputData;
import use_case.join_event.JoinEventInteractor;
import use_case.rate_buddy.RateBuddyInputData;
import use_case.rate_buddy.RateBuddyInteractor;

final class BehaviorStoreFixture {
    static final String ACTOR = "reader";
    static final String PEER = "buddy";
    static final String THIRD = "organizer";
    static final String EVENT = "study-hall";
    static final Instant START = Instant.parse("2026-12-01T15:00:00Z");
    static final Instant ENDS = START.plus(Event.DEFAULT_DURATION);
    static final Instant JOINED = START.minusSeconds(3600);
    private final DataAccessBundle bundle;

    BehaviorStoreFixture(boolean sqlite, Path file) {
        this(sqlite, file, START);
    }

    BehaviorStoreFixture(boolean sqlite, Path file, Instant starts) {
        if (sqlite) {
            bundle = new SqliteDataAccessBundle(file.toString());
        }
        else {
            bundle = new InMemoryDataAccessBundle();
        }
        for (String id : List.of(ACTOR, PEER, THIRD)) {
            assertTrue(bundle.signupDataAccess().saveUser(new CommonUserFactory().create(id, id, "fixture")));
        }
        bundle.createEventDataAccess().saveEvent(new Event(EVENT, Community.STUDY_ID, THIRD,
                "Study hall", "", 3, starts));
    }

    BehaviorHistoryStore store() {
        return new BehaviorHistoryStore(bundle.socialTransactions());
    }

    void join(String actor) {
        join(actor, JOINED);
    }

    void join(String actor, Instant joined) {
        final var model = new CommunityEventsViewModel();
        new JoinEventInteractor(bundle.joinEventDataAccess(), new JoinEventPresenter(model),
                (event, student, told) -> { },
                Clock.fixed(joined, ZoneOffset.UTC)).execute(new JoinEventInputData(actor, EVENT));
        assertEquals("", model.getState().getErrorMessage());
    }

    void survey(String actor, String peer, boolean met, Instant submitted) {
        final var answers = new RateBuddyInputData.Answers(met, 1, "NO", "OTHER", "Private text", "Private note");
        submit(new RateBuddyInputData(actor, peer, EVENT, answers), submitted);
    }

    void legacyRating(String actor, String peer, Instant submitted) {
        submit(new RateBuddyInputData(actor, peer, EVENT, 5, false, "Old note"), submitted);
    }

    private void submit(RateBuddyInputData input, Instant submitted) {
        final var model = new BuddyRatingViewModel();
        new RateBuddyInteractor(bundle.rateBuddyDataAccess(), new RateBuddyPresenter(model),
                Clock.fixed(submitted, ZoneOffset.UTC)).execute(input);
        assertEquals("", model.getState().getErrorMessage());
    }
}
