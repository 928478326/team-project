package data_access.social;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import entity.ActivityEvidence;
import entity.MeetupSignal;

/** Rows visible within one social feature transaction, including shared account fields. */
public interface SocialRows {
    /**
     * Reads a snapshot of the records in an account collection.
     * @param bucket record collection
     * @param owner profile owner ID
     * @return snapshot of key/value records
     */
    Map<String, String> entries(String bucket, String owner);

    /**
     * Reads one named record without loading the entire account collection.
     * @param bucket record collection
     * @param owner account that owns the record
     * @param key record identifier
     * @return stored value, or null if no record exists
     */
    String entry(String bucket, String owner, String key);

    /**
     * Counts the entries in one collection.
     * @param bucket record collection
     * @param owner collection owner
     * @return number of records
     */
    default int count(String bucket, String owner) {
        return entries(bucket, owner).size();
    }

    /**
     * Inserts or replaces a named record.
     * @param bucket record collection
     * @param owner profile owner ID
     * @param key record identifier
     * @param value value to store
     */
    void put(String bucket, String owner, String key, String value);

    /**
     * Reads the current public display name.
     * @param id student ID
     * @return public display name
     */
    String name(String id);

    /**
     * Reads the current public biography.
     * @param id student ID
     * @return public biography
     */
    String bio(String id);

    /**
     * Reads the current community selections.
     * @param id student ID
     * @return selected community IDs
     */
    Set<String> interests(String id);

    /**
     * Reads the structured fields of confirmed meetups involving this student in either direction.
     * @param actor student whose incoming and outgoing ratings are requested
     * @return feedback signals scoped to this student, with timestamps at millisecond precision
     */
    List<MeetupSignal> meetupSignals(String actor);

    /**
     * Reads one actor's qualified views and strongest participation evidence per event.
     * An explicit, current attendance answer is eligible only after its submission and the event start.
     * Edits replace prior answers. Existing join, event and survey timestamps use millisecond precision.
     * @param actor account whose activity is requested
     * @param asOf inclusive snapshot time
     * @return current evidence available by the snapshot time
     */
    List<ActivityEvidence> activityHistory(String actor, Instant asOf);

    /**
     * Verifies the account and subject, then retains the earliest visit for this local day.
     * @param actor account recording the view
     * @param view qualified event or community view
     * @param day Toronto date of the visit
     */
    void recordView(String actor, ActivityEvidence view, LocalDate day);

    /**
     * Looks up course codes in the student's current schedule.
     * @param userId enrolled student ID
     * @return canonical course codes
     */
    Set<String> courses(String userId);

    /**
     * Updates the shared account bio and interests.
     * @param id student ID
     * @param bio public biography
     * @param interests selected community IDs
     */
    void updateProfile(String id, String bio, Set<String> interests);
}
