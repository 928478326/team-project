package data_access.in_memory;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import entity.Community;
import entity.Event;
import entity.Participation;
import entity.User;
import use_case.browse_events.BrowseEventsDataAccessInterface;
import use_case.browse_events.BrowseEventsInputData;
import use_case.browse_events.BrowseEventsOutputData.EventItem;
import use_case.create_event.CreateEventDataAccessInterface;
import use_case.join_event.JoinEventDataAccessInterface;
import use_case.recommend_events.RecommendEventsDataAccessInterface;
import use_case.view_calendar.CalendarPeopleDataAccessInterface;
import use_case.view_calendar.ViewCalendarDataAccessInterface;

/**
 * In-memory event &amp; participation DAO implementing browse, create, atomic join, and calendar DAIs.
 */
public final class InMemoryEventDataAccess
        implements BrowseEventsDataAccessInterface, RecommendEventsDataAccessInterface,
                CreateEventDataAccessInterface,
                JoinEventDataAccessInterface,
                ViewCalendarDataAccessInterface,
                CalendarPeopleDataAccessInterface {

    private static final Comparator<Event> EVENT_ORDER =
            Comparator.comparing(Event::getStartsAt).thenComparing(Event::getEventId);

    private final InMemoryCampusBuddyStore store;

    public InMemoryEventDataAccess(InMemoryCampusBuddyStore store) {
        this.store = Objects.requireNonNull(store, "store must not be null");
    }

    @Override
    public boolean communityExists(String communityId) {
        synchronized (store) {
            return store.communitiesById().containsKey(communityId);
        }
    }

    @Override
    public List<Community> findAllCommunities() {
        synchronized (store) {
            return new ArrayList<>(store.communitiesById().values());
        }
    }

    @Override
    public List<Event> findEventsByCommunity(String communityId) {
        synchronized (store) {
            final boolean all = communityId == null
                    || communityId.isBlank()
                    || BrowseEventsInputData.ALL_COMMUNITIES.equalsIgnoreCase(communityId);
            final List<Event> result = new ArrayList<>();
            for (Event event : store.eventsById().values()) {
                if (all || event.getCommunityId().equalsIgnoreCase(communityId)) {
                    result.add(event);
                }
            }
            result.sort(EVENT_ORDER);
            return result;
        }
    }

    @Override
    public List<EventItem> findUpcomingEvents(String owner, Instant now, boolean includeSuggestions) {
        synchronized (store) {
            final Map<String, Integer> counts = new HashMap<>();
            for (Participation registration : store.participationsByKey().values()) {
                counts.merge(registration.getEventId(), 1, Integer::sum);
            }
            final List<EventItem> result = new ArrayList<>();
            for (Event event : store.eventsById().values()) {
                if (event.isOpenAt(now)) {
                    final boolean joined = hasUserJoined(owner, event.getEventId());
                    final int count = counts.getOrDefault(event.getEventId(), 0);
                    if (joined || includeSuggestions && event.hasRemainingSeat(count)) {
                        final String name = Optional.ofNullable(store.communitiesById().get(event.getCommunityId()))
                                .map(Community::getName).orElse(event.getCommunityId());
                        final String organizer = findUserById(event.getCreatorId()).map(User::getDisplayName)
                                .orElse("Unknown organizer");
                        result.add(new EventItem(event, name, organizer, count, joined, true));
                    }
                }
            }
            result.sort(Comparator.comparing(EventItem::getStartsAt).thenComparing(EventItem::getEventId));
            return result;
        }
    }

    @Override
    public Map<String, String> participantNames(String eventId) {
        final Map<String, String> names = new HashMap<>();
        synchronized (store) {
            for (Participation registration : store.participationsByKey().values()) {
                if (eventId.equals(registration.getEventId())) {
                    final User student = store.usersById().get(registration.getUserId());
                    names.put(student.getUserId(), student.getDisplayName());
                }
            }
        }
        return names;
    }

    @Override
    public int countParticipants(String eventId) {
        synchronized (store) {
            int count = 0;
            for (Participation participation : store.participationsByKey().values()) {
                if (participation.getEventId().equals(eventId)) {
                    count++;
                }
            }
            return count;
        }
    }

    @Override
    public boolean hasUserJoined(String userId, String eventId) {
        synchronized (store) {
            return store.participationsByKey()
                    .containsKey(InMemoryCampusBuddyStore.participationKey(userId, eventId));
        }
    }

    @Override
    public Optional<User> findUserById(String userId) {
        synchronized (store) {
            return Optional.ofNullable(store.usersById().get(userId));
        }
    }

    @Override
    public void saveEvent(Event event) {
        synchronized (store) {
            store.putEvent(event);
        }
    }

    @Override
    public Optional<Event> findEventById(String eventId) {
        synchronized (store) {
            return Optional.ofNullable(store.eventsById().get(eventId));
        }
    }

    @Override
    public JoinAttemptResult joinAtomically(String userId, String eventId, Instant now) {
        synchronized (store) {
            final Event event = store.eventsById().get(eventId);
            final JoinAttemptResult result;
            if (event == null) {
                result = new JoinAttemptResult(Outcome.EVENT_NOT_FOUND, 0, 0, null);
            }
            else {
                result = joinExistingEvent(userId, event, now);
            }
            return result;
        }
    }

    private JoinAttemptResult joinExistingEvent(String userId, Event event, Instant now) {
        final String eventId = event.getEventId();
        final String key = InMemoryCampusBuddyStore.participationKey(userId, eventId);
        final Participation existing = store.participationsByKey().get(key);
        final int count = countParticipants(eventId);
        final int capacity = event.getCapacity();
        final JoinAttemptResult result;
        if (existing != null) {
            result = new JoinAttemptResult(Outcome.ALREADY_JOINED, count, capacity, existing.getJoinedAt());
        }
        else if (!event.isOpenAt(now)) {
            result = new JoinAttemptResult(Outcome.EVENT_CLOSED, count, capacity, null);
        }
        else if (!event.hasRemainingSeat(count)) {
            result = new JoinAttemptResult(Outcome.FULL, count, capacity, null);
        }
        else {
            store.putParticipation(new Participation(userId, eventId, now));
            result = new JoinAttemptResult(Outcome.JOINED, count + 1, capacity, now);
        }
        return result;
    }

    @Override
    public List<Event> findJoinedEventsBetween(
            String userId, Instant inclusiveStart, Instant exclusiveEnd) {
        synchronized (store) {
            final List<Event> result = new ArrayList<>();
            for (Participation participation : store.participationsByKey().values()) {
                if (!participation.getUserId().equals(userId)) {
                    continue;
                }
                final Event event = store.eventsById().get(participation.getEventId());
                if (event != null
                        && !event.getStartsAt().isBefore(inclusiveStart)
                        && event.getStartsAt().isBefore(exclusiveEnd)) {
                    result.add(event);
                }
            }
            result.sort(EVENT_ORDER);
            return result;
        }
    }
}
