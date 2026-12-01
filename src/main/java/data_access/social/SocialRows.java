package data_access.social;

import java.util.Map;
import java.util.Set;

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
     * Updates the shared account bio and interests.
     * @param id student ID
     * @param bio public biography
     * @param interests selected community IDs
     */
    void updateProfile(String id, String bio, Set<String> interests);
}
