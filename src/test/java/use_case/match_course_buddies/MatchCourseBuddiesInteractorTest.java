package use_case.match_course_buddies;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import data_access.in_memory.InMemoryCampusBuddyStore;
import data_access.in_memory.InMemoryScheduleDataAccess;
import entity.CourseEnrollment;
import entity.DefaultCourseMatchStrategy;
import entity.PrivateProfile;
import entity.PublicProfile;
import entity.User;
import entity.WeekendStyle;

class MatchCourseBuddiesInteractorTest {

    private MatchCourseBuddiesInteractor interactor;
    private TestPresenter presenter;
    private InMemoryCampusBuddyStore store;

    @BeforeEach
    void setUp() {
        store = new InMemoryCampusBuddyStore();

        store.putUser(createTestUser("u-henry", "Henry"));
        store.putUser(createTestUser("u-gracie", "Gracie"));
        store.putUser(createTestUser("u-james", "James"));
        store.putUser(createTestUser("u-alex", "Alex"));
        store.putUser(createTestUser("u-herry", "Herry"));

        store.putEnrollment(new CourseEnrollment(
            "u-henry", "CSC207H1F", "LEC0101", "TUT0201"));

        store.putEnrollment(new CourseEnrollment(
            "u-gracie", "CSC207H1F", "LEC0101", "TUT0201"));

        store.putEnrollment(new CourseEnrollment(
            "u-james", "CSC207H1F", "LEC0101", "TUT0301"));

        store.putEnrollment(new CourseEnrollment(
            "u-alex", "CSC207H1F", "LEC5101", ""));

        store.putEnrollment(new CourseEnrollment(
            "u-gracie", "STA247H1F", "LEC0101", "TUT0101"));

        final InMemoryScheduleDataAccess dataAccess =
            new InMemoryScheduleDataAccess(store);

        presenter = new TestPresenter();

        interactor = new MatchCourseBuddiesInteractor(
            dataAccess,
            new DefaultCourseMatchStrategy(),
            presenter, (actor, peer) -> true);
    }

    private static User createTestUser(
        String userId, String displayName) {
        return new User(
            userId,
            userId,
            "test-password-hash",
            new PublicProfile(
                displayName,
                "",
                "contact-" + userId,
                WeekendStyle.STUDY_FOCUS,
                Set.of()));
    }

    @Test
    void courseMatchesRespectBothStudentsDiscoveryConsent() {
        final var gated = new MatchCourseBuddiesInteractor(new InMemoryScheduleDataAccess(store),
                new DefaultCourseMatchStrategy(), presenter, (actor, id) -> "u-henry".equals(id));
        gated.execute(new MatchCourseBuddiesInputData("u-henry", "ALL"));
        assertTrue(presenter.output.getMatches().isEmpty());
        gated.execute(new MatchCourseBuddiesInputData("u-gracie", "ALL"));
        assertTrue(presenter.output.getInfoMessage().contains("Enable matching"));
    }

    @Test
    void testAllMatches() {
        interactor.execute(new MatchCourseBuddiesInputData(
                "u-henry", "ALL"));

        assertNotNull(presenter.output);
        assertNull(presenter.error);

        final List<MatchCourseBuddiesOutputData.MatchItem> matches =
                presenter.output.getMatches();

        assertEquals(3, matches.size());

        assertEquals("u-gracie", matches.get(0).getUserId());
        assertEquals(60, matches.get(0).getMatchScore());

        assertEquals("u-james", matches.get(1).getUserId());
        assertEquals(30, matches.get(1).getMatchScore());

        assertEquals("u-alex", matches.get(2).getUserId());
        assertEquals(10, matches.get(2).getMatchScore());
    }

    @Test
    void matchingHonoursTheCandidatesContactPreference() {
        final User gracie = store.usersById().get("u-gracie");
        store.putUser(gracie.withPrivateProfile(new PrivateProfile("", false)));
        interactor.execute(new MatchCourseBuddiesInputData("u-henry", "ALL"));
        assertEquals(PrivateProfile.HIDDEN_CONTACT_PLACEHOLDER, presenter.output.getMatches().get(0).getContactInfo());

        store.putUser(gracie.withPrivateProfile(new PrivateProfile("", true)));
        interactor.execute(new MatchCourseBuddiesInputData("u-henry", "ALL"));
        assertEquals(gracie.getContactInfo(), presenter.output.getMatches().get(0).getContactInfo());
    }

    @Test
    void testSameLectureFilter() {
        interactor.execute(new MatchCourseBuddiesInputData(
                "u-henry", "SAME_LEC"));

        assertNotNull(presenter.output);

        final List<MatchCourseBuddiesOutputData.MatchItem> matches =
                presenter.output.getMatches();

        assertEquals(2, matches.size());
        assertEquals("u-gracie", matches.get(0).getUserId());
        assertEquals("u-james", matches.get(1).getUserId());
        assertNull(presenter.error);
    }

    @Test
    void testSameTutorialFilter() {
        interactor.execute(new MatchCourseBuddiesInputData(
                "u-henry", "SAME_TUT"));

        assertNotNull(presenter.output);

        final List<MatchCourseBuddiesOutputData.MatchItem> matches =
                presenter.output.getMatches();

        assertEquals(1, matches.size());
        assertEquals("u-gracie", matches.get(0).getUserId());
        assertEquals(60, matches.get(0).getMatchScore());
        assertNull(presenter.error);
    }

    @Test
    void testExcludeCurrentUser() {
        interactor.execute(new MatchCourseBuddiesInputData(
                "u-henry", "ALL"));

        assertNotNull(presenter.output);

        for (MatchCourseBuddiesOutputData.MatchItem item
                : presenter.output.getMatches()) {
            assertNotEquals("u-henry", item.getUserId());
        }
    }

    @Test
    void testEmptySchedule() {
        interactor.execute(new MatchCourseBuddiesInputData(
                "u-herry", "ALL"));

        assertNotNull(presenter.output);
        assertTrue(presenter.output.getMatches().isEmpty());
        assertNull(presenter.error);
    }

    @Test
    void testInvalidFilter() {
        interactor.execute(new MatchCourseBuddiesInputData(
                "u-henry", "INVALID"));

        assertNotNull(presenter.error);
        assertNull(presenter.output);
    }

    @Test
    void testBlankUserId() {
        interactor.execute(new MatchCourseBuddiesInputData(
                "", "ALL"));

        assertNotNull(presenter.error);
        assertNull(presenter.output);
    }

    @Test
    void testOverlapSummary() {
        interactor.execute(new MatchCourseBuddiesInputData(
                "u-henry", "ALL"));

        assertNotNull(presenter.output);

        final List<String> summaries = presenter.output
                .getMatches()
                .get(0)
                .getOverlapSummaries();

        assertEquals(1, summaries.size());
        assertTrue(summaries.get(0).contains("CSC207H1F"));
        assertTrue(summaries.get(0).contains("LEC0101"));
        assertTrue(summaries.get(0).contains("TUT0201"));
    }

    @Test
    void testEqualScoreSorting() {
        interactor.execute(new MatchCourseBuddiesInputData(
                "u-alex", "ALL"));

        assertNotNull(presenter.output);

        final List<MatchCourseBuddiesOutputData.MatchItem> matches =
                presenter.output.getMatches();

        assertEquals(3, matches.size());

        assertEquals("u-gracie", matches.get(0).getUserId());
        assertEquals("u-henry", matches.get(1).getUserId());
        assertEquals("u-james", matches.get(2).getUserId());

        for (MatchCourseBuddiesOutputData.MatchItem item : matches) {
            assertEquals(10, item.getMatchScore());
        }
    }

    @Test
    void testNoMatchesAfterFiltering() {
        interactor.execute(new MatchCourseBuddiesInputData(
                "u-alex", "SAME_LEC"));

        assertNotNull(presenter.output);
        assertTrue(presenter.output.getMatches().isEmpty());
        assertEquals("No matching buddies found.",
                presenter.output.getInfoMessage());
        assertNull(presenter.error);
    }

    @Test
    void testStorageUnavailable() {
        final MatchCourseBuddiesDataAccessInterface unavailableStorage =
                new MatchCourseBuddiesDataAccessInterface() {

                    @Override
                    public List<CourseEnrollment> findEnrollmentsByUser(String userId) {
                        throw new UnsupportedOperationException();
                    }

                    @Override
                    public List<CourseEnrollment> findEnrollmentsByCourseCodes(
                            Set<String> courseCodes) {
                        throw new UnsupportedOperationException();
                    }

                    @Override
                    public Map<String, User> findUsersByIds(Set<String> userIds) {
                        throw new UnsupportedOperationException();
                    }
                };

        interactor = new MatchCourseBuddiesInteractor(
                unavailableStorage,
                new DefaultCourseMatchStrategy(),
                presenter, (actor, peer) -> true);

        interactor.execute(new MatchCourseBuddiesInputData(
                "u-henry", "ALL"));

        assertNull(presenter.output);
        assertEquals(
                "Course matching storage is unavailable. Please try again.",
                presenter.error);
    }

    private static final class TestPresenter
            implements MatchCourseBuddiesOutputBoundary {

        private MatchCourseBuddiesOutputData output;
        private String error;

        @Override
        public void prepareSuccessView(
                MatchCourseBuddiesOutputData outputData) {
            this.output = outputData;
            this.error = null;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            this.error = errorMessage;
            this.output = null;
        }
    }
}
