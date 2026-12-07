package interface_adapter.social;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import use_case.direct_messages.MessageInputBoundary;
import use_case.discover_people.DiscoveryInputBoundary;
import use_case.import_timetable.TimetableInputBoundary;
import use_case.social_profile.Availability;
import use_case.social_profile.ProfileForm;
import use_case.social_profile.ProfileInputBoundary;

/** Maps Swing actions to use cases using the currently authenticated account. */
public final class SocialController {
    private final PropertyChangeSupport matching = new PropertyChangeSupport(this);
    private final Supplier<String> currentUser;
    private final ProfileInputBoundary profiles;
    private final DiscoveryInputBoundary discovery;
    private final MessageInputBoundary messages;
    private final TimetableInputBoundary timetables;

    public SocialController(Supplier<String> currentUser, ProfileInputBoundary profiles,
            DiscoveryInputBoundary discovery, MessageInputBoundary messages, TimetableInputBoundary timetables) {
        this.currentUser = currentUser;
        this.profiles = profiles;
        this.discovery = discovery;
        this.messages = messages;
        this.timetables = timetables;
    }

    /**
     * Loads the current student's editable questionnaire.
     * @return owner questionnaire
     */
    public QuestionnaireState mine() {
        final String owner = actor();
        return new QuestionnaireState(owner, profiles.edit(owner));
    }

    /**
     * Validates and saves the owner's answers.
     * @param original answers displayed when this questionnaire opened
     * @param draft submitted form values
     * @return the saved questionnaire
     */
    public QuestionnaireState save(QuestionnaireState original, Answers draft) {
        final String owner = actor();
        final var form = new ProfileForm(draft.goals, draft.interests, draft.formats, draft.visibility,
                draft.bio, draft.photos, new Availability(draft.times, draft.place));
        profiles.save(owner, original.originalFor(owner), form);
        matching.firePropertyChange("matching", original.originalFor(owner).isMatching(), form.isMatching());
        return new QuestionnaireState(owner, form);
    }

    /**
     * Observes matching opt-in changes after a successful profile save.
     * @param listener matching preference listener
     */
    public void addMatchingListener(PropertyChangeListener listener) {
        matching.addPropertyChangeListener(listener);
    }

    /**
     * Opens the selected student's public card.
     * @param peer other student ID
     * @return public card
     */
    public PublicCardState card(String peer) {
        return new PublicCardState(profiles.open(actor(), peer));
    }

    /**
     * Opens the account's next eligible set of introductions.
     * @return eligible profile IDs in display order
     */
    public List<String> enter() {
        return discovery.enter(actor());
    }

    /**
     * Lists all eligible profiles in the current account's recommendation order.
     * @return public profile summaries
     */
    public List<PersonRow> recommendations() {
        return discovery.recommendations(actor()).stream().map(PersonRow::new).collect(Collectors.toUnmodifiableList());
    }

    /**
     * Opens the currently eligible profile selected from the recommendation list.
     * @param peer selected student
     * @return current public profile
     */
    public PublicCardState recommendedProfile(String peer) {
        return new PublicCardState(profiles.recommendedProfile(actor(), peer));
    }

    /**
     * Records a decision on a previously presented card.
     * @param peer other student ID
     * @param like true for a like and false for a pass
     */
    public void choose(String peer, boolean like) {
        discovery.decide(actor(), peer, like);
    }

    /**
     * Lists conversations visible to the signed-in participant.
     * @return match IDs and names
     */
    public Map<String, String> inbox() {
        return messages.inbox(actor());
    }

    /**
     * Reads the selected conversation in message order.
     * @param peer other student ID
     * @return messages in send order
     */
    public List<String> thread(String peer) {
        return messages.thread(actor(), peer);
    }

    /**
     * Reads the selected thread for the bubble view.
     * @param peer other participant
     * @return the ordered messages
     */
    public List<ChatLine> chat(String peer) {
        return messages.lines(actor(), peer).stream().map(ChatLine::new).collect(java.util.stream.Collectors.toList());
    }

    /**
     * Reads the inbox excerpts.
     * @return latest message preview for each conversation
     */
    public Map<String, String> previews() {
        return messages.previews(actor());
    }

    /**
     * Sends a text message to a mutual match.
     * @param peer other student ID
     * @param text message body
     */
    public void send(String peer, String text) {
        messages.send(actor(), peer, text);
    }

    /**
     * Requests free time from the chosen file.
     * @param type file media type
     * @param file selected file bytes
     * @return editable weekly free intervals
     */
    public String importTimes(String type, byte[] file) {
        return timetables.preview(type, file);
    }

    /**
     * Refreshes consent and photos before rendering an offered card.
     * @param peer offered student ID
     * @return current introduction
     */
    public PublicCardState introduction(String peer) {
        return new PublicCardState(profiles.introduction(actor(), peer));
    }

    private String actor() {
        final String id = currentUser.get();
        if (id == null || id.isBlank()) {
            throw new IllegalStateException("Sign in to use your profile.");
        }
        return id;
    }

    /** Owner-submitted form fields and the options used to render them. */
    public static final class Answers {
        public static final List<String> GOALS = ProfileForm.GOALS;
        public static final List<String> INTERESTS = ProfileForm.INTERESTS;
        public static final List<String> FORMATS = ProfileForm.FORMATS;
        public static final List<String> VISIBILITY = ProfileForm.VISIBILITY;
        private Set<String> goals = Set.of();
        private Set<String> interests = Set.of();
        private Set<String> formats = Set.of();
        private String visibility = "";
        private String bio = "";
        private List<String> photos = List.of();
        private String times = "";
        private String place = "";

        public void setGoals(Set<String> value) {
            goals = value;
        }

        public void setInterests(Set<String> value) {
            interests = value;
        }

        public void setFormats(Set<String> value) {
            formats = value;
        }

        public void setVisibility(String value) {
            visibility = value;
        }

        public void setBio(String value) {
            bio = value;
        }

        public void setPhotos(List<String> value) {
            photos = value;
        }

        public void setTimes(String value) {
            times = value;
        }

        public void setPlace(String value) {
            place = value;
        }
    }
}
