package interface_adapter.social;

import java.util.List;
import java.util.Set;

import use_case.social_profile.ProfileForm;

/** Display data for the signed-in student’s editable questionnaire. */
public final class QuestionnaireState {
    private final Set<String> goals;
    private final Set<String> interests;
    private final Set<String> formats;
    private final String visibility;
    private final String bio;
    private final List<String> photos;
    private final String times;
    private final String place;

    QuestionnaireState(ProfileForm data) {
        goals = data.getGoals();
        interests = data.getInterests();
        formats = data.getFormats();
        visibility = data.getVisibility();
        bio = data.getBio();
        photos = data.getPhotos();
        times = data.getAvailability().getTimes();
        place = data.getAvailability().getPlace();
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

    public String getVisibility() {
        return visibility;
    }

    public String getBio() {
        return bio;
    }

    public List<String> getPhotos() {
        return photos;
    }

    public String getTimes() {
        return times;
    }

    public String getPlace() {
        return place;
    }
}
