package use_case.match_course_buddies;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

import entity.CourseEnrollment;
import entity.CourseMatchScore;
import entity.CourseMatchStrategy;
import entity.User;

/**
 * Interactor for finding study buddies based on
 * shared courses, lecture sections and tutorial sections.
 */
public final class MatchCourseBuddiesInteractor
    implements MatchCourseBuddiesInputBoundary {

    private final MatchCourseBuddiesDataAccessInterface dataAccess;
    private final Predicate<String> acceptsMatches;
    private final CourseMatchStrategy scoringStrategy;
    private final MatchCourseBuddiesOutputBoundary outputBoundary;

    public MatchCourseBuddiesInteractor(
        MatchCourseBuddiesDataAccessInterface dataAccess,
        CourseMatchStrategy scoringStrategy,
        MatchCourseBuddiesOutputBoundary outputBoundary) {

        this(dataAccess, scoringStrategy, outputBoundary, id -> true);
    }

    public MatchCourseBuddiesInteractor(MatchCourseBuddiesDataAccessInterface dataAccess,
            CourseMatchStrategy scoringStrategy, MatchCourseBuddiesOutputBoundary outputBoundary,
            Predicate<String> acceptsMatches) {
        this.acceptsMatches = acceptsMatches;
        this.dataAccess = Objects.requireNonNull(dataAccess);
        this.scoringStrategy = Objects.requireNonNull(scoringStrategy);
        this.outputBoundary = Objects.requireNonNull(outputBoundary);
    }

    @Override
    public void execute(MatchCourseBuddiesInputData inputData) {

        final String userId = inputData.getUserId();
        final String filterMode = inputData.getFilterMode();

        // Validate input.
        if (userId.isBlank()) {
            outputBoundary.prepareFailView(
                "User ID must not be blank.");
        }

        else if (!isValidFilter(filterMode)) {
            outputBoundary.prepareFailView(
                "Invalid match filter.");
        }

        else {
            try {
                findMatches(userId, filterMode);
            }
            catch (UnsupportedOperationException | IllegalStateException exception) {
                outputBoundary.prepareFailView(
                    "Course matching storage is unavailable. Please try again.");
            }
        }
    }

    private void findMatches(String userId, String filterMode) {
        // Load the current user's schedule.
        final List<CourseEnrollment> myEnrollments =
            dataAccess.findEnrollmentsByUser(userId);

        if (!acceptsMatches.test(userId)) {
            outputBoundary.prepareSuccessView(new MatchCourseBuddiesOutputData(filterMode, List.of(),
                    "Enable matching on your card to discover course buddies."));
        }
        else if (myEnrollments.isEmpty()) {
            outputBoundary.prepareSuccessView(
                new MatchCourseBuddiesOutputData(
                    filterMode,
                    List.of(),
                    "Add courses to your schedule first."));
        }
        else {
            presentMatches(userId, filterMode, myEnrollments);
        }
    }

    private void presentMatches(String userId, String filterMode, List<CourseEnrollment> myEnrollments) {
        // Collect course codes.
        final Set<String> courseCodes = new HashSet<>();

        for (CourseEnrollment enrollment : myEnrollments) {
            courseCodes.add(enrollment.getCourseCode());
        }

        // Find enrollments sharing those course codes.
        final List<CourseEnrollment> allEnrollments =
            dataAccess.findEnrollmentsByCourseCodes(courseCodes);

        // Group candidate enrollments and exclude the current user.
        final Map<String, List<CourseEnrollment>> candidateEnrollments =
            new HashMap<>();

        for (CourseEnrollment enrollment : allEnrollments) {

            if (userId.equals(enrollment.getUserId()) || !acceptsMatches.test(enrollment.getUserId())) {
                continue;
            }

            candidateEnrollments
                .computeIfAbsent(
                    enrollment.getUserId(),
                    key -> new ArrayList<>())
                .add(enrollment);
        }

        // Retrieve candidate users.
        final Map<String, User> candidates =
            dataAccess.findUsersByIds(
                candidateEnrollments.keySet());

        // Evaluate and filter matches.
        final List<CourseMatchScore> scores = new ArrayList<>();

        for (User candidate : candidates.values()) {

            final CourseMatchScore score = scoringStrategy.evaluate(
                myEnrollments,
                candidate,
                candidateEnrollments.get(candidate.getUserId()));

            if (score.getTotalScore() > 0
                && matchesFilter(score, filterMode)) {
                scores.add(score);
            }
        }

        // Sort by score descending, then user ID ascending.
        scores.sort(
            Comparator.comparingInt(
                    CourseMatchScore::getTotalScore)
                .reversed()
                .thenComparing(
                    score -> score.getCandidate().getUserId()));

        // Convert domain results into output data.
        final List<MatchCourseBuddiesOutputData.MatchItem> matches =
            new ArrayList<>();

        for (CourseMatchScore score : scores) {
            matches.add(toMatchItem(score));
        }

        final String message;
        if (matches.isEmpty()) {
            message = "No matching buddies found.";
        }
        else {
            message = matches.size() + " matching buddies found.";
        }

        outputBoundary.prepareSuccessView(
            new MatchCourseBuddiesOutputData(
                filterMode,
                matches,
                message));
    }

    private boolean isValidFilter(String filterMode) {
        return MatchCourseBuddiesInputData.FILTER_ALL.equals(filterMode)
            || MatchCourseBuddiesInputData.FILTER_SAME_LEC.equals(filterMode)
            || MatchCourseBuddiesInputData.FILTER_SAME_TUT.equals(filterMode);
    }

    private boolean matchesFilter(
        CourseMatchScore score, String filterMode) {
        final boolean matches;
        switch (filterMode) {
            case MatchCourseBuddiesInputData.FILTER_SAME_LEC:
                matches = score.hasSameLec();
                break;
            case MatchCourseBuddiesInputData.FILTER_SAME_TUT:
                matches = score.hasSameTut();
                break;
            default:
                matches = true;
        }
        return matches;
    }

    private MatchCourseBuddiesOutputData.MatchItem toMatchItem(
        CourseMatchScore score) {

        final User candidate = score.getCandidate();

        final List<String> summaries = new ArrayList<>();

        for (CourseMatchScore.MatchedCourse course
            : score.getMatchedCourses()) {

            final StringBuilder summary =
                new StringBuilder(course.getCourseCode());

            if (course.isSameLec()) {
                summary.append(" / ")
                    .append(course.getLecSection());
            }

            if (course.isSameTut()) {
                summary.append(" / ")
                    .append(course.getTutSection());
            }

            summary.append(" (+")
                .append(course.getPoints())
                .append(" pts)");

            summaries.add(summary.toString());
        }

        return new MatchCourseBuddiesOutputData.MatchItem(
            candidate.getUserId(),
            candidate.getDisplayName(),
            candidate.getWeekendStyle().getDisplayName(),
            candidate.getPublicContactInfo(),
            score.getTotalScore(),
            summaries);
    }
}
