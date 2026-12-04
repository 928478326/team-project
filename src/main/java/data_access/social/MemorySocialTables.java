package data_access.social;

import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import data_access.in_memory.InMemoryCampusBuddyStore;
import entity.BuddyRating;
import entity.CourseEnrollment;
import entity.MeetupFeedback;
import entity.MeetupSignal;
import entity.User;

/** Demo social data shares the in-memory account directory and its synchronization lock. */
public final class MemorySocialTables implements SocialTransactions, SocialRows {
    private final InMemoryCampusBuddyStore accounts;
    private final Map<String, Map<String, String>> rows = new HashMap<>();

    public MemorySocialTables(InMemoryCampusBuddyStore accounts) {
        this.accounts = accounts;
    }

    @Override
    public <T> T transact(boolean write, Function<SocialRows, T> operation) {
        synchronized (accounts) {
            return operation.apply(this);
        }
    }

    @Override
    public Map<String, String> entries(String bucket, String owner) {
        return Map.copyOf(rows.getOrDefault(bucket + "/" + owner, Map.of()));
    }

    @Override
    public void put(String bucket, String owner, String key, String value) {
        rows.computeIfAbsent(bucket + "/" + owner, ignored -> new LinkedHashMap<>()).put(key, value);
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
