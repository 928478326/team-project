package interface_adapter.social;

import java.util.List;
import java.util.Set;

import use_case.social_profile.ProfileCard;

/** Display data for a public profile card. */
public final class PublicCardState {
    private final String name;
    private final String bio;
    private final Set<String> goals;
    private final Set<String> interests;
    private final Set<String> formats;
    private final List<String> photos;

    PublicCardState(ProfileCard data) {
        name = data.getName();
        bio = data.getBio();
        goals = data.getGoals();
        interests = data.getInterests();
        formats = data.getFormats();
        photos = data.getPhotos();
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
