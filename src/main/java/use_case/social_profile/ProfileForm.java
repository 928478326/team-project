package use_case.social_profile;

import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Registration answers. Photos are application-owned JPEGs encoded for storage. */
public final class ProfileForm {
    public static final List<String> GOALS = List.of("Study together", "Find an activity buddy", "Meet new friends");
    public static final List<String> INTERESTS = List.of("study", "sports", "gaming", "food", "chill");
    public static final List<String> FORMATS = List.of("One on one", "Small group", "Larger group");
    public static final String MATCH = "Public card + buddy matching";
    public static final String PUBLIC = "Public card only";
    public static final String PRIVATE = "Private card";
    public static final List<String> VISIBILITY = List.of(MATCH, PUBLIC, PRIVATE);
    public static final int PHOTO_LIMIT = 5;

    private static final int MAX_ENCODED_PHOTO = 2 * 1024 * 1024;
    private static final int BIO_LIMIT = 500;

    private final Set<String> goals;
    private final Set<String> interests;
    private final Set<String> formats;
    private final String visibility;
    private final String bio;
    private final List<String> photos;
    private final Availability availability;

    public ProfileForm(Set<String> goals, Set<String> interests, Set<String> formats, String visibility,
            String bio, List<String> photos, Availability availability) {
        this.goals = Set.copyOf(goals);
        this.interests = Set.copyOf(interests);
        this.formats = Set.copyOf(formats);
        this.visibility = Objects.toString(visibility, "");
        this.bio = bio.strip();
        this.photos = List.copyOf(photos);
        this.availability = availability;
    }

    /**
     * Checks the four required answers and bounds optional public content.
     * @throws IllegalArgumentException if a submitted value fails validation
     */
    public void validate() {
        requireSelection(goals, GOALS, "a current goal");
        requireSelection(interests, INTERESTS, "an interest");
        requireSelection(formats, FORMATS, "a participation preference");
        if (!VISIBILITY.contains(visibility)) {
            throw new IllegalArgumentException("Choose who can see your card and whether to match.");
        }
        if (bio.length() > BIO_LIMIT || photos.size() > PHOTO_LIMIT
                || photos.stream().anyMatch(ProfileForm::invalidPhoto)) {
            throw new IllegalArgumentException("Use up to 500 bio characters and five photos.");
        }
        availability.validate();
    }

    private static boolean invalidPhoto(String encoded) {
        // Galleries store the app's re-encoded JPEG, independent of the original upload path.
        return encoded.length() > MAX_ENCODED_PHOTO || !encoded.startsWith("/9j/")
                || !encoded.matches("[A-Za-z0-9+/]+={0,2}");
    }

    private static void requireSelection(Set<String> selected, List<String> options, String label) {
        if (selected.isEmpty() || !options.containsAll(selected)) {
            throw new IllegalArgumentException("Select at least one option for " + label + ".");
        }
    }

    /**
     * Compares every editable answer, including the shared account fields and gallery order.
     * @param other questionnaire loaded when editing began
     * @return whether both snapshots contain the same answers
     */
    public boolean hasSameAnswers(ProfileForm other) {
        return goals.equals(other.goals) && interests.equals(other.interests) && formats.equals(other.formats)
                && visibility.equals(other.visibility) && bio.equals(other.bio) && photos.equals(other.photos)
                && availability.getTimes().equals(other.availability.getTimes())
                && availability.getPlace().equals(other.availability.getPlace());
    }

    public Set<String> getGoals() {
        return goals;
    }

    public Set<String> getInterests() {
        return interests;
    }

    public Set<String> getFormats() {
        return formats;
    }

    public boolean isMatching() {
        return MATCH.equals(visibility);
    }

    public String getVisibility() {
        return visibility;
    }

    public String getBio() {
        return bio;
    }

    public List<String> getPhotos() {
        return photos;
    }

    public Availability getAvailability() {
        return availability;
    }
}
