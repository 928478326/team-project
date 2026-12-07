package data_access.demo;

import java.io.IOException;
import java.io.InputStream;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import entity.Community;
import entity.PublicProfile;
import entity.User;
import entity.WeekendStyle;
import use_case.social_profile.Availability;
import use_case.social_profile.ProfileForm;

/** Sample accounts and matching cards shared by the persistent and temporary campuses. */
public enum DemoStudent {
    JAMES("James", Photo.CAMERA, "CS undergrad organizing study groups & boardgame nights.",
            "discord: james_uoft", WeekendStyle.SOCIAL_EVENTS, Community.STUDY_ID, Community.SPORTS_ID,
            Community.GAMING_ID),
    HERRY("Herry", Photo.COFFEE, "Always down for Robarts late-night coding and coffee.",
            "discord: herry_cs", WeekendStyle.STUDY_FOCUS, Community.STUDY_ID, Community.FOOD_ID),
    GRACIE("Gracie", Photo.CHELSEA, "Boardgames, bubble tea, and CSC207 debugging sessions.",
            "ig: @gracie.uoft", WeekendStyle.INDOOR_CHILL, Community.STUDY_ID, Community.GAMING_ID,
            Community.CHILL_ID),
    HENRY("Henry", Photo.CHELSEA, "Looking for cozy weekend boardgame & study buddies.",
            "discord: henry_csc207", WeekendStyle.INDOOR_CHILL, Community.STUDY_ID, Community.GAMING_ID,
            Community.CHILL_ID),
    ALEX("Alex", Photo.CAMERA, "Varsity gym & pickup basketball every Saturday morning.",
            "ig: @alex.athletics", WeekendStyle.OUTDOOR_ACTIVE, Community.SPORTS_ID, Community.FOOD_ID),
    MAYA("Maya", Photo.COFFEE, "I like trying a new lunch spot after afternoon labs.",
            "", WeekendStyle.SOCIAL_EVENTS, Community.FOOD_ID, Community.CHILL_ID),
    NOOR("Noor", Photo.CAMERA, "Looking for a running partner for the paths around campus.",
            "", WeekendStyle.OUTDOOR_ACTIVE, Community.SPORTS_ID),
    RAVI("Ravi", Photo.CHELSEA, "Happy to teach a new board game or join a weekend tournament.",
            "", WeekendStyle.INDOOR_CHILL, Community.GAMING_ID);

    public static final String DEFAULT_PASSWORD = "pass1234";
    private final Photo photo;
    private final PublicProfile profile;

    DemoStudent(String displayName, Photo photo, String bio, String contact, WeekendStyle style,
            String... interests) {
        this.photo = photo;
        profile = new PublicProfile(displayName, bio, contact, style, Set.of(interests));
    }

    /**
     * Uses the lower-case name on the login form.
     * @return sample login name
     */
    public String username() {
        return name().toLowerCase(Locale.ROOT);
    }

    /**
     * Identifies this student across both campus stores.
     * @return stable account ID used by sample activities and profiles
     */
    public String id() {
        return "u-" + username();
    }

    /**
     * Returns the login password for this sample student.
     * @return the sample credential
     */
    public String password() {
        String result = DEFAULT_PASSWORD;
        if (this == HENRY) {
            result = "12345678";
        }
        return result;
    }

    /**
     * Creates the initial account for the target storage implementation.
     * @param passwordHash demo password encoded by the target campus
     * @return initial user record
     */
    public User account(String passwordHash) {
        return new User(id(), username(), passwordHash, profile);
    }

    /**
     * Builds the initial matching card from the sample biography and photo.
     * @return initial questionnaire and bundled photo
     * @throws IllegalStateException if reading the sample gallery fails
     */
    public ProfileForm matchingCard() {
        final String resource = "/demo-profiles/" + photo.name().toLowerCase(Locale.ROOT) + ".jpg";
        try (InputStream image = DemoStudent.class.getResourceAsStream(resource)) {
            final String encoded = Base64.getEncoder().encodeToString(Objects.requireNonNull(image).readAllBytes());
            return new ProfileForm(Set.of("Find an activity buddy"), profile.getInterestedCommunityIds(),
                    Set.of("Small group"), ProfileForm.MATCH, profile.getBio(), List.of(encoded),
                    new Availability("", ""));
        }
        catch (IOException ex) {
            throw new IllegalStateException("Could not load sample profile photo.", ex);
        }
    }

    /** Bundled sample gallery images. */
    private enum Photo {
        CAMERA, CHELSEA, COFFEE
    }
}
