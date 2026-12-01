package interface_adapter.social;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

import use_case.direct_messages.MessageInputBoundary;
import use_case.discover_people.DiscoveryInputBoundary;
import use_case.discover_people.IcebreakerInputBoundary;
import use_case.import_timetable.TimetableInputBoundary;
import use_case.social_profile.Availability;
import use_case.social_profile.ProfileCard;
import use_case.social_profile.ProfileForm;
import use_case.social_profile.ProfileInputBoundary;

/** Maps Swing actions to use cases using the currently authenticated account. */
public final class SocialController {
    private final Supplier<String> currentUser;
    private final ProfileInputBoundary profiles;
    private final DiscoveryInputBoundary discovery;
    private final MessageInputBoundary messages;
    private final TimetableInputBoundary timetables;

    private final IcebreakerInputBoundary openers;

    public SocialController(Supplier<String> currentUser, ProfileInputBoundary profiles,
            DiscoveryInputBoundary discovery, MessageInputBoundary messages, TimetableInputBoundary timetables,
            IcebreakerInputBoundary openers) {
        this.currentUser = currentUser;
        this.profiles = profiles;
        this.discovery = discovery;
        this.messages = messages;
        this.timetables = timetables;
        this.openers = openers;
    }

    /**
     * Loads the current student's editable questionnaire.
     * @return owner questionnaire
     */
    public ProfileForm mine() {
        return profiles.edit(actor());
    }

    /**
     * Validates and saves the owner's answers.
     * @param draft submitted form values
     */
    public void save(Answers draft) {
        final var form = new ProfileForm(draft.goals, draft.interests, draft.formats, draft.visibility,
                draft.bio, draft.photos, new Availability(draft.times, draft.place));
        profiles.save(actor(), form);
    }

    /**
     * Opens the selected student's public card.
     * @param peer other student ID
     * @return public card
     */
    public ProfileCard card(String peer) {
        return profiles.open(actor(), peer);
    }

    /**
     * Opens the account's next eligible set of introductions.
     * @return eligible profile IDs in display order
     */
    public List<String> enter() {
        return discovery.enter(actor());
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
     * @throws IllegalArgumentException when the round or pair is no longer eligible
     */
    public ProfileCard introduction(String peer) {
        final var card = profiles.introduction(peer);
        requireIntroduction(peer);
        return card;
    }

    /**
     * Rechecks the active offer immediately before either view displays a reserved profile.
     * @param peer buddy whose profile was loaded
     * @throws IllegalArgumentException if this offer is no longer available
     */
    public void requireIntroduction(String peer) {
        if (!discovery.canIntroduce(actor(), peer)) {
            throw new IllegalArgumentException("This introduction is no longer available.");
        }
    }

    /**
     * Reads the evidence attached to the current student's offered card.
     * @param peer reserved buddy
     * @return coarse reasons for this match
     */
    public List<String> matchReasons(String peer) {
        return currentReasons(actor(), peer);
    }

    /**
     * Captures the requesting account before the view schedules an optional opener off the event thread.
     * @param peer buddy on the displayed card
     * @return a task that rechecks the offer before and after the provider call
     * @throws IllegalArgumentException from the task if the offer or its evidence changes
     */
    public Supplier<String> openerFor(String peer) {
        final String viewer = actor();
        return () -> {
            final List<String> reasons = currentReasons(viewer, peer);
            final String question = openers.suggest(reasons);
            if (!reasons.equals(currentReasons(viewer, peer))) {
                throw new IllegalArgumentException("This introduction has changed.");
            }
            return question;
        };
    }

    private List<String> currentReasons(String viewer, String peer) {
        if (!viewer.equals(currentUser.get())) {
            throw new IllegalArgumentException("The signed-in student has changed.");
        }
        final List<String> reasons = discovery.reasons(viewer, peer);
        if (reasons.isEmpty() && !discovery.canIntroduce(viewer, peer)) {
            throw new IllegalArgumentException("This introduction is no longer available.");
        }
        return reasons;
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
