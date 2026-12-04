package entity;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import entity.ActivityEvidence.Kind;

/** A student's time-decayed topic history, shared by event, buddy and community recommendations. */
public final class TopicAffinity {
    /** History points for a candidate with no evidence in any matching topic. */
    public static final double NEUTRAL_POINTS = 10.0;
    static final int STRONG_HALF_LIFE_DAYS = 30;
    private static final double MAX_POINTS = 20.0;
    private static final double JOIN_WEIGHT = 3.0;
    private static final double MET_WEIGHT = 5.0;
    private static final double VIEW_WEIGHT = 0.25;
    private static final double VIEW_CAP = 2.0;
    private static final int VIEW_HALF_LIFE_DAYS = 7;
    private static final double NANOS_PER_SECOND = 1_000_000_000.0;
    private static final long SECONDS_PER_DAY = Duration.ofDays(1).toSeconds();
    private static final Map<Kind, Double> STRONG_WEIGHTS = Map.of(Kind.JOIN, JOIN_WEIGHT, Kind.MET, MET_WEIGHT);
    // Strongest stages come first. Within a stage the first timestamp is the one that earned credit.
    private static final Comparator<ActivityEvidence> BY_STAGE_THEN_TIME = Comparator
            .comparingDouble((ActivityEvidence item) -> STRONG_WEIGHTS.getOrDefault(item.getKind(), 0.0)).reversed()
            .thenComparing(ActivityEvidence::getOccurredAt).thenComparing(ActivityEvidence::getSubjectId)
            .thenComparing(ActivityEvidence::getCommunityId);
    private final Map<String, Double> strongByTopic = new HashMap<>();
    private final Map<String, Double> viewsByTopic = new HashMap<>();

    /**
     * Precomputes topic weights for one user at one scoring instant.
     * @param history that user's observations, in any order
     * @param asOf inclusive cutoff for observations and reference time for decay
     */
    public TopicAffinity(List<ActivityEvidence> history, Instant asOf) {
        final List<ActivityEvidence> eligible = history.stream().filter(item -> !item.getOccurredAt().isAfter(asOf))
                .sorted(BY_STAGE_THEN_TIME).collect(Collectors.toList());
        final Set<String> committedEvents = new HashSet<>();
        final Map<Kind, Map<String, LocalDate>> lastViewDates = Map.of(
                Kind.EVENT_VIEW, new HashMap<>(), Kind.COMMUNITY_VIEW, new HashMap<>());
        for (ActivityEvidence item : eligible) {
            final Kind kind = item.getKind();
            final String subject = item.getSubjectId();
            if (STRONG_WEIGHTS.containsKey(kind)) {
                if (committedEvents.add(subject)) {
                    addWeight(strongByTopic, item, asOf, STRONG_WEIGHTS.get(kind), STRONG_HALF_LIFE_DAYS);
                }
            }
            else if (kind == Kind.COMMUNITY_VIEW || !committedEvents.contains(subject)) {
                final LocalDate day = item.getTorontoDate();
                if (!day.equals(lastViewDates.get(kind).put(subject, day))) {
                    addWeight(viewsByTopic, item, asOf, VIEW_WEIGHT, VIEW_HALF_LIFE_DAYS);
                }
            }
        }
    }

    /**
     * Scores the evidence attached to the candidate's distinct topics.
     * @param candidateTopics community IDs or interest tags describing this candidate
     * @return history points out of twenty, with ten for a candidate without matching history
     */
    public double historyPoints(Set<String> candidateTopics) {
        final Set<String> topics = candidateTopics.stream().map(ActivityEvidence::canonicalCommunity)
                .collect(Collectors.toCollection(TreeSet::new));
        double strong = 0.0;
        double views = 0.0;
        for (String topic : topics) {
            strong += strongByTopic.getOrDefault(topic, 0.0);
            views += viewsByTopic.getOrDefault(topic, 0.0);
        }
        final double participation = NEUTRAL_POINTS * strong / (1.0 + strong);
        return Math.min(MAX_POINTS, NEUTRAL_POINTS + participation + Math.min(VIEW_CAP, views));
    }

    private static void addWeight(Map<String, Double> weights, ActivityEvidence item, Instant asOf,
            double weight, int halfLifeDays) {
        weights.merge(item.getCommunityId(), weight * decay(item.getOccurredAt(), asOf, halfLifeDays), Double::sum);
    }

    static double decay(Instant occurredAt, Instant asOf, int halfLifeDays) {
        final Duration elapsed = Duration.between(occurredAt, asOf);
        final double ageDays = (elapsed.getSeconds() + elapsed.getNano() / NANOS_PER_SECOND) / SECONDS_PER_DAY;
        return Math.pow(2.0, -ageDays / halfLifeDays);
    }
}
