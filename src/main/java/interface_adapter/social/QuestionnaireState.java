package interface_adapter.social;

import java.util.List;
import java.util.Set;

import use_case.social_profile.ProfileForm;

/** Display data for the signed-in student’s editable questionnaire. */
public final class QuestionnaireState {
    private final String owner;
    private final ProfileForm answers;

    QuestionnaireState(String owner, ProfileForm answers) {
        this.owner = owner;
        this.answers = answers;
    }

    ProfileForm originalFor(String actor) {
        if (!owner.equals(actor)) {
            throw new IllegalStateException("This questionnaire belongs to a different account.");
        }
        return answers;
    }

    public Set<String> getGoals() {
        return answers.getGoals();
    }

    public Set<String> getInterests() {
        return answers.getInterests();
    }

    public Set<String> getFormats() {
        return answers.getFormats();
    }

    public String getVisibility() {
        return answers.getVisibility();
    }

    public String getBio() {
        return answers.getBio();
    }

    public List<String> getPhotos() {
        return answers.getPhotos();
    }

    public String getTimes() {
        return answers.getAvailability().getTimes();
    }

    public String getPlace() {
        return answers.getAvailability().getPlace();
    }
}
