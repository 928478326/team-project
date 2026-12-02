package use_case.social_profile;

/** Atomic storage of the questionnaire and its owned photos. */
public interface ProfileDataAccessInterface {
    /**
     * Loads the owner's questionnaire, public bio and stored photos.
     * @param id student ID
     * @return current profile answers and gallery
     */
    ProfileForm read(String id);

    /**
     * Compares the original answers and writes the replacement in the same transaction.
     * @param id student ID
     * @param original questionnaire loaded for editing
     * @param form validated profile answers
     * @return whether the replacement was stored
     */
    boolean writeIfUnchanged(String id, ProfileForm original, ProfileForm form);

    /**
     * Returns the student's display name.
     * @param id student ID
     * @return current display name
     */
    String displayName(String id);
}
