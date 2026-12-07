package data_access.social;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import data_access.demo.DemoStudent;
import data_access.in_memory.InMemoryCampusBuddyStore;
import entity.ActivityEvidence;
import entity.ActivityEvidence.Kind;
import entity.BuddyRating;
import entity.CourseEnrollment;
import entity.Event;
import entity.MeetupFeedback;
import entity.MeetupSignal;
import entity.Participation;
import entity.User;

/** Demo social data shares the in-memory account directory and its synchronization lock. */
public final class MemorySocialTables implements SocialTransactions, SocialRows {
    private final InMemoryCampusBuddyStore accounts;
    private final Map<String, Map<String, String>> rows = new HashMap<>();

    public MemorySocialTables(InMemoryCampusBuddyStore accounts) {
        this.accounts = accounts;
    }

    /**
     * Opens the temporary social directory with matching cards for its seeded accounts.
     * @param accounts sample student directory
     * @return the directory with its initial cards
     */
    public static MemorySocialTables withSampleCards(InMemoryCampusBuddyStore accounts) {
        final var tables = new MemorySocialTables(accounts);
        final var cards = new CardStore(tables);
        for (DemoStudent student : DemoStudent.values()) {
            cards.write(student.id(), student.matchingCard());
        }
        DemoConversations.install(tables, EnumSet.allOf(DemoStudent.class));
        return tables;
    }

    @Override
    public <T> T transact(boolean write, Function<SocialRows, T> operation) {
        synchronized (accounts) {
            return operation.apply(this);
        }
    }

    @Override
    public Map<String, String> entries(String bucket, String owner) {
        return Map.copyOf(rows.getOrDefault(bucket + '/' + owner, Map.of()));
    }

    @Override
    public String entry(String bucket, String owner, String key) {
        return rows.getOrDefault(bucket + '/' + owner, Map.of()).get(key);
    }

    @Override
    public void put(String bucket, String owner, String key, String value) {
        rows.computeIfAbsent(bucket + '/' + owner, ignored -> new LinkedHashMap<>()).put(key, value);
    }

    @Override
    public String name(String id) {
        return user(id).getDisplayName();
    }

    @Override
    public String bio(String id) {
        return user(id).getBio();
    }

    @Override
    public Set<String> interests(String id) {
        return user(id).getInterestedCommunityIds();
    }

    @Override
    public List<MeetupSignal> meetupSignals(String actor) {
        final List<MeetupSignal> signals = new ArrayList<>();
        for (BuddyRating rating : accounts.ratingsByKey().values()) {
            final MeetupFeedback feedback = rating.getFeedback();
            if (feedback.hasMet() && (actor.equals(rating.getRaterId()) || actor.equals(rating.getRateeId()))) {
                signals.add(new MeetupSignal(rating.getRaterId(), rating.getRateeId(), rating.getEventId(),
                        rating.getRatedAt().truncatedTo(ChronoUnit.MILLIS), feedback.getScore(),
                        feedback.getMeetAgain(), feedback.getFocus()));
            }
        }
        return signals;
    }

    @Override
    public List<ActivityEvidence> activityHistory(String actor, Instant asOf) {
        final List<ActivityEvidence> result = new ArrayList<>();
        for (ActivityEvidence visit : accounts.visitsByActor().getOrDefault(actor, Map.of()).values()) {
            if (!visit.getOccurredAt().isAfter(asOf)) {
                result.add(visit);
            }
        }
        final Set<String> confirmed = confirmedEvents(actor, asOf);
        for (Participation join : accounts.participationsByKey().values()) {
            if (actor.equals(join.getUserId()) && !join.getJoinedAt().truncatedTo(ChronoUnit.MILLIS).isAfter(asOf)) {
                final Event event = accounts.eventsById().get(join.getEventId());
                if (event != null) {
                    result.add(participation(join, event, confirmed, asOf));
                }
            }
        }
        return result;
    }

    private Set<String> confirmedEvents(String actor, Instant asOf) {
        final Set<String> confirmed = new LinkedHashSet<>();
        for (BuddyRating rating : accounts.ratingsByKey().values()) {
            if (actor.equals(rating.getRaterId()) && rating.getFeedback().hasMet()
                    && rating.getFeedback().getFocus() != null
                    && !rating.getRatedAt().truncatedTo(ChronoUnit.MILLIS).isAfter(asOf)) {
                confirmed.add(rating.getEventId());
            }
        }
        return confirmed;
    }

    private static ActivityEvidence participation(Participation join, Event event,
            Set<String> confirmed, Instant asOf) {
        Kind kind = Kind.JOIN;
        Instant at = join.getJoinedAt().truncatedTo(ChronoUnit.MILLIS);
        final Instant starts = event.getStartsAt().truncatedTo(ChronoUnit.MILLIS);
        if (confirmed.contains(event.getEventId()) && !starts.isAfter(asOf)) {
            kind = Kind.MET;
            at = starts;
        }
        return new ActivityEvidence(kind, event.getEventId(), event.getCommunityId(), at);
    }

    @Override
    public void recordView(String actor, ActivityEvidence view, LocalDate day) {
        user(actor);
        final String community = view.getCommunityId();
        if (!accounts.communitiesById().containsKey(community)) {
            throw new IllegalArgumentException("Unknown community.");
        }
        if (view.getKind() == Kind.EVENT_VIEW) {
            final Event event = accounts.eventsById().get(view.getSubjectId());
            if (event == null || !community.equals(event.getCommunityId())) {
                throw new IllegalArgumentException("Unknown event in this community.");
            }
        }
        final String key = String.join(":", day.toString(), view.getKind().name(), view.getSubjectId());
        final var bySubject = accounts.visitsByActor().computeIfAbsent(actor, ignored -> new HashMap<>());
        final ActivityEvidence previous = bySubject.get(key);
        if (previous == null || view.getOccurredAt().isBefore(previous.getOccurredAt())) {
            bySubject.put(key, view);
        }
    }

    @Override
    public Set<String> courses(String userId) {
        final Set<String> codes = new LinkedHashSet<>();
        for (CourseEnrollment enrollment : accounts.enrollmentsByKey().values()) {
            if (userId.equals(enrollment.getUserId())) {
                codes.add(enrollment.getCourseCode());
            }
        }
        return codes;
    }

    @Override
    public void updateProfile(String id, String bio, Set<String> interests) {
        final User user = user(id);
        accounts.putUser(user.withProfile(user.getDisplayName(), bio, user.getContactInfo(),
                user.getWeekendStyle(), interests));
    }

    private User user(String id) {
        final User found = accounts.usersById().get(id);
        if (found == null) {
            throw new IllegalArgumentException("Unknown student.");
        }
        return found;
    }
}
