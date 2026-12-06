package entity;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Locale;
import java.util.Objects;

/** A dated observation from one student's activity in a community or one of its events. */
public final class ActivityEvidence {
    private static final ZoneId TORONTO = ZoneId.of("America/Toronto");

    /** The action that supplied this observation. Views have already met the dwell requirement. */
    public enum Kind {
        EVENT_VIEW, COMMUNITY_VIEW, JOIN, MET
    }

    private final Kind kind;
    private final String subjectId;
    private final String communityId;
    private final Instant occurredAt;

    /**
     * Constructs an observation. Event IDs retain their case, while communities have lowercase IDs.
     * @param kind recorded action
     * @param subjectId event ID, or the community ID for a community view
     * @param communityId community to which the action belongs
     * @param occurredAt time of the action, or time the view qualified
     * @throws IllegalArgumentException if IDs are blank or a community view names a different community
     */
    public ActivityEvidence(Kind kind, String subjectId, String communityId, Instant occurredAt) {
        this.kind = Objects.requireNonNull(kind, "kind");
        this.communityId = canonicalCommunity(requireId(communityId));
        String subject = requireId(subjectId);
        if (kind == Kind.COMMUNITY_VIEW) {
            subject = canonicalCommunity(subject);
            if (!subject.equals(this.communityId)) {
                throw new IllegalArgumentException("A community view must refer to its own community.");
            }
        }
        this.subjectId = subject;
        this.occurredAt = Objects.requireNonNull(occurredAt, "occurredAt");
    }

    static String canonicalCommunity(String value) {
        return value.trim().toLowerCase(Locale.ROOT);
    }

    private static String requireId(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("An activity subject and its community must both have an ID.");
        }
        return value.trim();
    }

    public Kind getKind() {
        return kind;
    }

    public String getSubjectId() {
        return subjectId;
    }

    public String getCommunityId() {
        return communityId;
    }

    /**
     * Returns the local day on which the action earned daily credit.
     * @return the observation's Toronto calendar date
     */
    public LocalDate getTorontoDate() {
        return getOccurredAt().atZone(TORONTO).toLocalDate();
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }
}
