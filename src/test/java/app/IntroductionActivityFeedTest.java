package app;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import data_access.social.CardStore;
import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import use_case.social_profile.Availability;
import use_case.social_profile.ProfileForm;
import view.MainShellView;

/** Replays a profile decision from the introduction use case against the real Swing activity feed. */
class IntroductionActivityFeedTest {
    private static final String ACTOR = "student";
    private static final String OBSERVER = "observer";
    private static final String GAMES = "Game night";
    private static final String STUDY = "Study hall";
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-01T15:00:00Z"), AppBuilder.TORONTO_ZONE);

    @Test
    void likesAndLegacyWeightsCannotBreakAnActivityTieAfterRestart(@TempDir Path folder) throws Exception {
        final String file = folder.resolve("introductions.db").toString();
        final var campus = ActivityRecommendationsFeatureTest.accounts(file);
        final var cards = new CardStore(campus.socialTransactions());
        final String photo;
        try (var image = getClass().getResourceAsStream("/demo-profiles/coffee.jpg")) {
            photo = Base64.getEncoder().encodeToString(Objects.requireNonNull(image).readAllBytes());
        }
        cards.write(ACTOR, new ProfileForm(Set.of("Study together"), Set.of("chill"), Set.of("Small group"),
                ProfileForm.MATCH, "", List.of(photo), new Availability("", "")));
        cards.write(OBSERVER, new ProfileForm(Set.of("Study together"), Set.of("study"), Set.of("Small group"),
                ProfileForm.MATCH, "", List.of(photo), new Availability("", "")));
        ActivityRecommendationsFeatureTest.seed(campus, "a", "gaming", GAMES);
        ActivityRecommendationsFeatureTest.seed(campus, "b", "study", STUDY);
        SwingUtilities.invokeAndWait(() -> assertFirstEvent(campus, GAMES));

        SwingUtilities.invokeAndWait(() -> {
            final var session = new SessionViewModel();
            session.setState(SessionState.loggedIn(ACTOR, ACTOR, ACTOR));
            final var introductions = SocialFeature.install(new MainShellView(session), session, campus, CLOCK);
            assertEquals(List.of(OBSERVER), introductions.enter());
            introductions.choose(OBSERVER, true);
        });

        campus.socialTransactions().transact(true, rows -> {
            rows.put("weights", ACTOR, "study", "800");
            return null;
        });
        final var reopened = new SqliteDataAccessBundle(file);
        SwingUtilities.invokeAndWait(() -> assertFirstEvent(reopened, GAMES));
    }

    private static void assertFirstEvent(DataAccessBundle campus, String expected) {
        assertEquals(expected, ActivityRecommendationsFeatureTest.firstEvent(ActivityRecommendationsFeatureTest.open(
                campus, ACTOR)));
    }
}
