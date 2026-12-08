package data_access.in_memory;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import data_access.EventChangeRules;
import data_access.EventDataAccess;
import entity.Community;
import entity.Event;
import entity.Participation;
import entity.User;
import use_case.browse_events.BrowseEventsInputData;
import use_case.cancel_event.CancelEventDataAccessInterface;
import use_case.edit_event.EditEventDataAccessInterface;
import use_case.join_event.JoinEventDataAccessInterface;
import use_case.leave_event.LeaveEventDataAccessInterface;
import use_case.view_agenda.AgendaEvent;

/**
 * In-memory event &amp; participation DAO implementing browse, create, atomic join, and calendar DAIs.
 */
public final class InMemoryEventDataAccess
        implements EventDataAccess {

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
    public List<AgendaEvent> findUpcomingEvents(String owner, Instant now, boolean includeSuggestions) {
        synchronized (store) {
            final Map<String, Integer> counts = new HashMap<>();
            for (Participation registration : store.participationsByKey().values()) {
                counts.merge(registration.getEventId(), 1, Integer::sum);
            }
            final List<AgendaEvent> result = new ArrayList<>();
            for (Event event : store.eventsById().values()) {
                if (event.isOpenAt(now)) {
                    final boolean joined = hasUserJoined(owner, event.getEventId());
                    final int count = counts.getOrDefault(event.getEventId(), 0);
                    if (joined || includeSuggestions && event.hasRemainingSeat(count)) {
                        final String name = Optional.ofNullable(store.communitiesById().get(event.getCommunityId()))
                                .map(Community::getName).orElse(event.getCommunityId());
                        final String organizer = findUserById(event.getCreatorId()).map(User::getDisplayName)
                                .orElse("Unknown organizer");
                        result.add(new AgendaEvent(event, name, organizer, count, joined));
                    }
                }
            }
            result.sort(Comparator.comparing(AgendaEvent::getStartsAt).thenComparing(AgendaEvent::getEventId));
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
    public void saveEventWithOrganizer(Event event, Instant joinedAt) {
        synchronized (store) {
            store.putEvent(event);
            store.putParticipation(new Participation(event.getCreatorId(), event.getEventId(), joinedAt));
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
                result = new JoinAttemptResult(JoinEventDataAccessInterface.Outcome.EVENT_NOT_FOUND, 0, 0, null);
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
            result = new JoinAttemptResult(JoinEventDataAccessInterface.Outcome.ALREADY_JOINED, count,
                    capacity, existing.getJoinedAt());
        }
        else if (!event.isOpenAt(now)) {
            result = new JoinAttemptResult(JoinEventDataAccessInterface.Outcome.EVENT_CLOSED, count, capacity, null);
        }
        else if (!event.hasRemainingSeat(count)) {
            result = new JoinAttemptResult(JoinEventDataAccessInterface.Outcome.FULL, count, capacity, null);
        }
        else {
            store.putParticipation(new Participation(userId, eventId, now));
            result = new JoinAttemptResult(JoinEventDataAccessInterface.Outcome.JOINED, count + 1, capacity, now,
                    event, participantIds(eventId));
        }
        return result;
    }

    @Override
    public LeaveAttemptResult leaveAtomically(String userId, String eventId, Instant now) {
        synchronized (store) {
            final Event event = store.eventsById().get(eventId);
            final String key = InMemoryCampusBuddyStore.participationKey(userId, eventId);
            final LeaveEventDataAccessInterface.Outcome outcome = EventChangeRules.leave(event,
                    store.participationsByKey().containsKey(key), userId, now);
            List<String> remaining = List.of();
            if (outcome == LeaveEventDataAccessInterface.Outcome.LEFT) {
                store.participationsByKey().remove(key);
                remaining = participantIds(eventId);
            }
            return new LeaveAttemptResult(outcome, event, remaining);
        }
    }

    @Override
    public EditAttemptResult updateAtomically(Event edited, Instant now) {
        synchronized (store) {
            final Event stored = store.eventsById().get(edited.getEventId());
            final List<String> joined = participantIds(edited.getEventId());
            final EditEventDataAccessInterface.Outcome outcome =
                    EventChangeRules.edit(stored, edited, joined.size(), now);
            List<String> notified = List.of();
            if (outcome == EditEventDataAccessInterface.Outcome.UPDATED) {
                store.putEvent(stored.withDetails(edited.getTitle(), edited.getDescription(),
                        edited.getCapacity(), edited.getStartsAt(), edited.getEndsAt()));
                notified = joined;
            }
            return new EditAttemptResult(outcome, joined.size(), notified);
        }
    }

    @Override
    public CancelAttemptResult cancelAtomically(String eventId, Instant now) {
        synchronized (store) {
            Event event = store.eventsById().get(eventId);
            final CancelEventDataAccessInterface.Outcome outcome = EventChangeRules.cancel(event, now);
            List<String> joined = List.of();
            if (outcome == CancelEventDataAccessInterface.Outcome.CANCELLED) {
                event = event.cancel();
                store.putEvent(event);
                joined = participantIds(eventId);
            }
            return new CancelAttemptResult(outcome, event, joined);
        }
    }

    /**
     * Lists who joined an event, earliest first, so notices go out in a stable order.
     *
     * @param eventId event ID
     * @return IDs of the students who joined
     */
    private List<String> participantIds(String eventId) {
        final List<Participation> joined = new ArrayList<>();
        for (Participation participation : store.participationsByKey().values()) {
            if (participation.getEventId().equals(eventId)) {
                joined.add(participation);
            }
        }
        joined.sort(Comparator.comparing(Participation::getJoinedAt).thenComparing(Participation::getUserId));
        final List<String> ids = new ArrayList<>();
        for (Participation participation : joined) {
            ids.add(participation.getUserId());
        }
        return ids;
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
                if (event != null && !event.isCancelled()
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
