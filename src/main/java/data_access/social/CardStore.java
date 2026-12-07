package data_access.social;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.json.JSONArray;
import org.json.JSONObject;

import entity.DiscoverySignals;
import entity.MeetupRanking;
import use_case.social_profile.Availability;
import use_case.social_profile.ProfileCard;
import use_case.social_profile.ProfileDataAccessInterface;
import use_case.social_profile.ProfileForm;

/** Keeps shared bio and interests in the account record; loads gallery bytes only when displaying a card. */
public final class CardStore implements ProfileDataAccessInterface {
    private static final String VISIBILITY = "visibility";
    private static final String GOALS = "goals";
    private static final String FORMATS = "formats";
    private static final String CARDS = "cards";
    private static final String GALLERY = "gallery";
    private static final String DETAILS = "details";
    private static final String TIMES = "times";
    private static final String PLACE = "place";
    private final SocialTransactions transactions;

    private final Clock clock;

    public CardStore(SocialTransactions transactions) {
        this(transactions, Clock.systemUTC());
    }

    public CardStore(SocialTransactions transactions, Clock clock) {
        this.clock = clock;
        this.transactions = transactions;
    }

    @Override
    public ProfileForm read(String id) {
        return transactions.transact(false, rows -> read(rows, id));
    }

    private static ProfileForm read(SocialRows rows, String id) {
        final JSONObject meta = metadata(rows, id);
        final List<String> photos = list(new JSONArray(rows.entries(GALLERY, id).getOrDefault("photos", "[]")));
        return new ProfileForm(Set.copyOf(list(meta.optJSONArray(GOALS))), rows.interests(id),
                Set.copyOf(list(meta.optJSONArray(FORMATS))), meta.optString(VISIBILITY), rows.bio(id),
                photos, new Availability(meta.optString(TIMES), meta.optString(PLACE)));
    }

    @Override
    public ProfileCard recommendedProfile(String actor, String peer) {
        return transactions.transact(false, rows -> {
            IntroductionStore.requireEligible(rows, actor, peer, clock.instant());
            return new ProfileCard(peer, rows.name(peer), read(rows, peer));
        });
    }

    @Override
    public ProfileCard introduction(String actor, String peer) {
        return transactions.transact(false, rows -> {
            IntroductionStore.activeCard(rows, actor, peer, clock.instant());
            final ProfileForm form = read(rows, peer);
            return new ProfileCard(peer, rows.name(peer), form, sharedPreference(rows, actor, form));
        });
    }

    private static String sharedPreference(SocialRows rows, String actor, ProfileForm form) {
        final JSONObject own = metadata(rows, actor);
        final var common = Stream.of(list(own.optJSONArray(FORMATS)).stream().filter(form.getFormats()::contains),
                rows.interests(actor).stream().filter(form.getInterests()::contains),
                list(own.optJSONArray(GOALS)).stream().filter(form.getGoals()::contains));
        return common.flatMap(values -> values.sorted()).findFirst().orElse("");
    }

    @Override
    public boolean writeIfUnchanged(String id, ProfileForm original, ProfileForm form) {
        return transactions.transact(true, rows -> {
            final boolean unchanged = read(rows, id).hasSameAnswers(original);
            if (unchanged) {
                write(rows, id, form);
            }
            return unchanged;
        });
    }

    /**
     * Populates a profile during demo seeding.
     * @param id seeded account ID
     * @param form profile for the account
     */
    public void write(String id, ProfileForm form) {
        transactions.transact(true, rows -> {
            write(rows, id, form);
            return null;
        });
    }

    /**
     * Writes matching answers and roster eligibility in the caller's account transaction.
     * @param rows transaction-local campus data
     * @param id account ID
     * @param form matching questionnaire
     */
    public static void write(SocialRows rows, String id, ProfileForm form) {
        final JSONObject meta = new JSONObject().put(GOALS, new JSONArray(form.getGoals()))
                .put(FORMATS, new JSONArray(form.getFormats())).put(VISIBILITY, form.getVisibility())
                .put(TIMES, form.getAvailability().getTimes()).put(PLACE, form.getAvailability().getPlace());
        rows.updateProfile(id, form.getBio(), form.getInterests());
        rows.put(CARDS, id, DETAILS, meta.toString());
        rows.put(GALLERY, id, "photos", new JSONArray(form.getPhotos()).toString());
        rows.put("roster", "", id, Boolean.toString(ProfileForm.MATCH.equals(form.getVisibility())
                && !form.getPhotos().isEmpty()));
    }

    @Override
    public String displayName(String id) {
        return transactions.transact(false, rows -> rows.name(id));
    }

    static JSONObject metadata(SocialRows rows, String id) {
        return new JSONObject(rows.entries(CARDS, id).getOrDefault(DETAILS, "{}"));
    }

    /**
     * Checks the saved matching choice without loading private availability or gallery bytes into the UI.
     * @param actor current viewer
     * @param id candidate account
     * @return whether this student participates in matching
     */
    public boolean acceptsMatches(String actor, String id) {
        return transactions.transact(false, rows -> {
            final var history = new MeetupRanking(actor, rows.meetupSignals(actor), clock.instant());
            return IntroductionStore.permitsPair(rows, actor, id, history);
        });
    }

    static boolean matching(SocialRows rows, String id) {
        return ProfileForm.MATCH.equals(metadata(rows, id).optString(VISIBILITY));
    }

    static DiscoverySignals signals(SocialRows rows, String id) {
        final JSONObject meta = metadata(rows, id);
        return new DiscoverySignals(rows.interests(id), Set.copyOf(list(meta.optJSONArray(GOALS))),
                Set.copyOf(list(meta.optJSONArray(FORMATS))), rows.courses(id), meta.optString(TIMES),
                meta.optString(PLACE));
    }

    static List<String> list(JSONArray array) {
        final List<String> result = new ArrayList<>();
        if (array != null) {
            array.forEach(value -> result.add(value.toString()));
        }
        return result;
    }
}
