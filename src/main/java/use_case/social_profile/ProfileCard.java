package use_case.social_profile;

import java.util.List;
import java.util.Set;

/** Public projection of a discovery profile, without private schedule or location. */
public final class ProfileCard {
    private final String id;
    private final String name;
    private final String bio;
    private final Set<String> goals;
    private final Set<String> interests;
    private final Set<String> formats;
    private final List<String> photos;

    private final String sharedPreference;

    public ProfileCard(String id, String name, ProfileForm form) {
        this(id, name, form, "");
    }

    public ProfileCard(String id, String name, ProfileForm form, String sharedPreference) {
        this.sharedPreference = sharedPreference;
        this.id = id;
        this.name = name;
        this.bio = form.getBio();
        this.goals = form.getGoals();
        this.interests = form.getInterests();
        this.formats = form.getFormats();
        this.photos = form.getPhotos();
    }

    public String getSharedPreference() {
        return sharedPreference;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getBio() {
        return bio;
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

    public List<String> getPhotos() {
        return photos;
    }
}
