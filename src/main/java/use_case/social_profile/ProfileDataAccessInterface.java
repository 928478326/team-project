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
     * Reads an active reservation and its visible card in one transaction.
     * @param viewer signed-in student who reserved the card
     * @param target offered student ID
     * @return current card if both students still permit the introduction
     */
    ProfileCard introduction(String viewer, String target);

    /**
     * Reads public details in the same transaction as the recommendation consent check.
     * @param viewer signed-in student
     * @param target selected student
     * @return current public profile
     */
    ProfileCard recommendedProfile(String viewer, String target);

    /**
     * Returns the student's display name.
     * @param id student ID
     * @return current display name
     */
    String displayName(String id);
}
