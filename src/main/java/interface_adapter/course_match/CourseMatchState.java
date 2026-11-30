package interface_adapter.course_match;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * UI state for the Course Schedule &amp; Study Buddy Matching view.
 *
 * <p><b>Owner: Track C (Course Matching &amp; Buddy Rating Lead)</b>
 */
public final class CourseMatchState {

    private String filterMode = "ALL";
    private List<EnrollmentRow> enrollments = Collections.emptyList();
    private List<MatchRow> matches = Collections.emptyList();
    private String statusMessage = "";
    private String errorMessage = "";

    public String getFilterMode() {
        return filterMode;
    }

    public void setFilterMode(String filterMode) {
        this.filterMode = Objects.toString(filterMode, "ALL");
    }

    public List<EnrollmentRow> getEnrollments() {
        return enrollments;
    }

    public void setEnrollments(List<EnrollmentRow> enrollments) {
        this.enrollments = Collections.unmodifiableList(new ArrayList<>(
                Objects.requireNonNullElse(enrollments, Collections.emptyList())));
    }

    public List<MatchRow> getMatches() {
        return matches;
    }

    public void setMatches(List<MatchRow> matches) {
        this.matches = Collections.unmodifiableList(new ArrayList<>(
                Objects.requireNonNullElse(matches, Collections.emptyList())));
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    public void setStatusMessage(String statusMessage) {
        this.statusMessage = Objects.toString(statusMessage, "");
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = Objects.toString(errorMessage, "");
    }

    /**
     * Formatted row representing one enrolled course.
     */
    public static final class EnrollmentRow {

        private final String courseCode;
        private final String courseTitle;
        private final String lecSection;
        private final String tutSection;

        public EnrollmentRow(
                String courseCode, String courseTitle, String lecSection, String tutSection) {
            this.courseCode = courseCode;
            this.courseTitle = courseTitle;
            this.lecSection = lecSection;
            this.tutSection = tutSection;
        }

        public String getCourseCode() {
            return courseCode;
        }

        public String getCourseTitle() {
            return courseTitle;
        }

        public String getLecSection() {
            return lecSection;
        }

        public String getTutSection() {
            return tutSection;
        }
    }

    /**
     * Formatted row representing one matched study buddy.
     */
    public static final class MatchRow {

        private final String userId;
        private final String displayName;
        private final String weekendStyleLabel;
        private final String contactInfo;
        private final int matchScore;
        private final List<String> overlapSummaries;

        public MatchRow(
                String userId,
                String displayName,
                String weekendStyleLabel,
                String contactInfo,
                int matchScore,
                List<String> overlapSummaries) {
            this.userId = userId;
            this.displayName = displayName;
            this.weekendStyleLabel = weekendStyleLabel;
            this.contactInfo = contactInfo;
            this.matchScore = matchScore;
            this.overlapSummaries = Collections.unmodifiableList(new ArrayList<>(
                    Objects.requireNonNullElse(overlapSummaries, Collections.emptyList())));
        }

        public String getUserId() {
            return userId;
        }

        public String getDisplayName() {
            return displayName;
        }

        public String getWeekendStyleLabel() {
            return weekendStyleLabel;
        }

        public String getContactInfo() {
            return contactInfo;
        }

        public int getMatchScore() {
            return matchScore;
        }

        public List<String> getOverlapSummaries() {
            return overlapSummaries;
        }
    }
}
