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
     * Loads an active introduction and its public profile within one consent snapshot.
     * @param viewer signed-in account
     * @param target reserved peer
     * @return public card while both students still permit the introduction
     */
    ProfileCard introduction(String viewer, String target);

    /**
     * Stores the complete questionnaire and gallery.
     * @param id student ID
     * @param form validated profile answers
     */
    void write(String id, ProfileForm form);

    /**
     * Returns the student's display name.
     * @param id student ID
     * @return current display name
     */
    String displayName(String id);
}
