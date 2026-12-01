package data_access.social;

import java.util.List;
import java.util.Map;
import java.util.Set;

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
