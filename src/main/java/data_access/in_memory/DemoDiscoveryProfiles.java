package data_access.in_memory;

import java.io.IOException;
import java.io.InputStream;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import data_access.social.CardStore;
import data_access.social.SocialTransactions;
import entity.User;
import use_case.social_profile.Availability;
import use_case.social_profile.ProfileForm;

/** Adds sample cards solely to the seeded, process-local demo. */
public final class DemoDiscoveryProfiles {
    private DemoDiscoveryProfiles() {
    }

    /**
     * Adds discovery cards to the demo accounts.
     * @param social temporary campus social tables
     * @param accounts seeded student accounts
     */
    public static void seed(SocialTransactions social, Map<String, User> accounts) {
        final CardStore cards = new CardStore(social);
        final Map<String, String> images = Map.of("james", "camera", "gracie", "chelsea", "herry", "coffee",
                "henry", "chelsea", "alex", "camera");
        for (User user : accounts.values()) {
            final String image = images.get(user.getUsername());
            final ProfileForm profile = new ProfileForm(Set.of("Find an activity buddy"),
                    user.getInterestedCommunityIds(), Set.of("Small group"), ProfileForm.MATCH, user.getBio(),
                    List.of(photo(image)), new Availability("", ""));
            cards.write(user.getUserId(), profile);
        }
    }

    private static String photo(String name) {
        try (InputStream stream = DemoDiscoveryProfiles.class.getResourceAsStream("/demo-profiles/" + name + ".jpg")) {
            return Base64.getEncoder().encodeToString(Objects.requireNonNull(stream).readAllBytes());
        }
        catch (IOException ex) {
            throw new IllegalStateException("Demo gallery could not be loaded.", ex);
        }
    }
}
