package use_case.check_conflicts;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import entity.ClassTimes;
import entity.WeeklyClassTime;

/** Checks known class and activity collisions without invoking the join use case. */
public final class CheckConflictsInteractor implements CheckConflictsInputBoundary {
    private final ConflictEventSource events;
    private final CourseTimeSource classes;
    private final CheckConflictsOutputBoundary output;
    private final ZoneId zone;
    private final DateTimeFormatter formatter;

    public CheckConflictsInteractor(ConflictEventSource events, CourseTimeSource classes,
            CheckConflictsOutputBoundary output, ZoneId zone) {
        this.events = Objects.requireNonNull(events);
        this.classes = Objects.requireNonNull(classes);
        this.output = Objects.requireNonNull(output);
        this.zone = Objects.requireNonNull(zone);
        this.formatter = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm").withZone(zone);
    }

    @Override
    public void execute(CheckConflictsInputData inputData) {
        if (inputData.getUserId().isBlank() || inputData.getEventId().isBlank()) {
            output.prepareFailView("Sign in and choose an activity before checking conflicts.");
        }
        else {
            check(inputData);
        }
    }

    private void check(CheckConflictsInputData inputData) {
        try {
            final Optional<ConflictEvent> target = events.findTarget(inputData.getEventId());
            if (target.isEmpty()) {
                output.prepareFailView("The selected activity no longer exists.");
            }
            else {
                output.prepareSuccessView(evaluate(inputData.getUserId(), target.get()));
            }
        }
        catch (IllegalStateException | IllegalArgumentException exception) {
            output.prepareFailView("Could not check your schedule. Please refresh and try again.");
        }
    }

    private CheckConflictsOutputData evaluate(String userId, ConflictEvent target) {
        final List<String> conflicts = new ArrayList<>();
        final List<String> limitations = new ArrayList<>();
        final List<WeeklyClassTime> meetings = ClassTimes.parse(classes.loadClassTimes(userId));
        if (meetings.isEmpty()) {
            limitations.add("No course times entered. Add your actual class times in Course Times.");
        }
        for (WeeklyClassTime meeting : meetings) {
            if (meeting.overlaps(target.getWindow(), zone)) {
                conflicts.add("Class: " + meeting.describe());
            }
        }
        if (target.getWindow().getEnd() == null) {
            limitations.add("The activity has no recorded end time; later overlaps cannot be ruled out.");
        }
        if (checkJoinedEvents(userId, target, conflicts)) {
            limitations.add("Some joined activities have no recorded end time; other overlaps may exist.");
        }
        return new CheckConflictsOutputData(conflicts, limitations, meetings.isEmpty());
    }

    private boolean checkJoinedEvents(String userId, ConflictEvent target, List<String> conflicts) {
        boolean unknownEnd = false;
        for (ConflictEvent joined : events.findJoinedCandidates(userId, target)) {
            if (!joined.getEventId().equals(target.getEventId())) {
                if (joined.getWindow().overlaps(target.getWindow())) {
                    conflicts.add("Joined activity: " + joined.getTitle() + " ("
                            + formatter.format(joined.getWindow().getStart()) + ")");
                }
                if (joined.getWindow().getEnd() == null) {
                    unknownEnd = true;
                }
            }
        }
        return unknownEnd;
    }
}
