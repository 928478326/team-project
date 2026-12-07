package use_case.social_profile;

/** Owner questionnaire and public profile operations. */
public interface ProfileInputBoundary {
    /**
     * Loads answers for the owner to edit.
     * @param owner profile owner ID
     * @return owner's questionnaire and gallery
     */
    ProfileForm edit(String owner);

    /**
     * Validates and saves the owner's answers.
     * @param owner profile owner ID
     * @param original questionnaire loaded for this edit
     * @param answers completed questionnaire
     */
    void save(String owner, ProfileForm original, ProfileForm answers);

    /**
     * Returns the visible portion of a profile.
     * @param viewer signed-in viewer ID
     * @param target requested student ID
     * @return visible profile card
     */
    ProfileCard open(String viewer, String target);

    /**
     * Reloads a reserved card for display in the introduction deck.
     * @param viewer signed-in student who reserved the card
     * @param target offered student ID
     * @return public details of the still-eligible student
     */
    ProfileCard introduction(String viewer, String target);

    /**
     * Opens a profile from the ranked list after checking its current eligibility.
     * @param viewer signed-in student
     * @param target selected student
     * @return current public profile
     */
    ProfileCard recommendedProfile(String viewer, String target);
}
