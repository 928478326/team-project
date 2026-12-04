package use_case.edit_event;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import entity.Event;
import use_case.edit_event.EditEventDataAccessInterface.EditAttemptResult;
import use_case.edit_event.EditEventDataAccessInterface.Outcome;

/**
 * Interactor implementing the Edit Event use case.
 *
 * <p>The organizer can change the title, description, capacity and start time until the event
 * starts. The fields follow the same rules as publishing, the capacity cannot drop below the number
 * of students who already joined, and participants are told about the change. Saving the same
 * details again changes nothing and sends no notice.
 *
 * <p>The form fields are checked here. The capacity against the current participants, and whether
 * the event is still open, are checked by the atomic storage step
 * ({@link EditEventDataAccessInterface#updateAtomically}) in the same operation that saves the edit,
 * so a student who joins at the same moment cannot push the event over its new capacity.
 *
 * <p><b>Owner: James (events and communities)</b>
 */
public final class EditEventInteractor implements EditEventInputBoundary {

    /** Expected local date-time pattern in the configured Toronto zone. */
    public static final String DATE_TIME_PATTERN = "yyyy-MM-dd HH:mm";

    /**
     * Same layout as {@link #DATE_TIME_PATTERN}, but with {@code uuuu} so that STRICT resolving
     * rejects impossible dates such as {@code 2026-02-30}.
     */
    private static final DateTimeFormatter START_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm").withResolverStyle(ResolverStyle.STRICT);

    private static final String NOT_FOUND = "This event no longer exists.";
    private static final String CANCELLED = "A cancelled event cannot be edited.";
    private static final String ALREADY_STARTED =
            "This event has already started, so it can no longer be edited.";

    private final EditEventDataAccessInterface dataAccess;
    private final EditEventOutputBoundary outputBoundary;
    private final EditEventNotifier notifier;
    private final Clock clock;
    private final ZoneId zoneId;

    public EditEventInteractor(
            EditEventDataAccessInterface dataAccess,
            EditEventOutputBoundary outputBoundary,
            EditEventNotifier notifier,
            Clock clock,
            ZoneId zoneId) {
        this.dataAccess = Objects.requireNonNull(dataAccess, "dataAccess must not be null");
        this.outputBoundary =
                Objects.requireNonNull(outputBoundary, "outputBoundary must not be null");
        this.notifier = Objects.requireNonNull(notifier, "notifier must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
        this.zoneId = Objects.requireNonNull(zoneId, "zoneId must not be null");
    }

    @Override
    public void execute(EditEventInputData inputData) {
        if (inputData.getUserId().isEmpty()) {
            outputBoundary.prepareFailView("Sign in before editing an event.");
        }
        else if (inputData.getEventId().isEmpty()) {
            outputBoundary.prepareFailView("Choose an event to edit.");
        }
        else {
            edit(inputData);
        }
    }

    private void edit(EditEventInputData inputData) {
        try {
            final Optional<Event> event = dataAccess.findEventById(inputData.getEventId());
            final String problem = event.map(found -> check(found, inputData)).orElse(NOT_FOUND);
            if (problem.isEmpty()) {
                save(event.get(), inputData);
            }
            else {
                outputBoundary.prepareFailView(problem);
            }
        }
        catch (IllegalStateException ex) {
            outputBoundary.prepareFailView("Could not save your changes. Please try again.");
        }
    }

    /**
     * Checks who is asking, whether the event as read can still change, and then the form fields.
     *
     * @param event event to edit
     * @param inputData edited form fields
     * @return user-facing problem, or an empty string when the edit is allowed
     */
    private String check(Event event, EditEventInputData inputData) {
        String problem = "";
        if (!event.isOrganizer(inputData.getUserId())) {
            problem = "Only the organizer can edit this event.";
        }
        if (problem.isEmpty()) {
            problem = problemFor(stateOf(event, clock.instant()), 0);
        }
        if (problem.isEmpty()) {
            problem = validateFields(inputData);
        }
        return problem;
    }

    private String validateFields(EditEventInputData inputData) {
        String error = "";
        if (inputData.getTitle().isBlank()) {
            error = "Enter an event title.";
        }
        if (error.isEmpty()) {
            error = validateCapacity(inputData.getCapacityText());
        }
        if (error.isEmpty()) {
            error = validateStartTime(inputData.getStartsAtLocalText());
        }
        return error;
    }

    /**
     * Checks the capacity against the {@link Event} limits. Whether it still fits everyone who
     * joined is checked when the edit is saved.
     *
     * @param capacityText raw capacity text
     * @return user-facing problem, or an empty string when the capacity is in range
     */
    private static String validateCapacity(String capacityText) {
        final String error;
        if (parseCapacity(capacityText).isEmpty()) {
            error = "Capacity must be a whole number from " + Event.MIN_CAPACITY
                    + " to " + Event.MAX_CAPACITY + ".";
        }
        else {
            error = "";
        }
        return error;
    }

    private String validateStartTime(String startsAtLocalText) {
        final Optional<LocalDateTime> local = parseLocalStart(startsAtLocalText);
        final String error;
        if (local.isEmpty()) {
            error = "Enter the start time as " + DATE_TIME_PATTERN + " (for example 2026-12-03 14:00).";
        }
        else if (isSkippedByClockChange(local.get())) {
            error = "That time does not exist in Toronto because the clocks move forward for "
                    + "daylight saving. Choose a different start time.";
        }
        else if (!toInstant(local.get()).isAfter(clock.instant())) {
            error = "The start time must be in the future.";
        }
        else {
            error = "";
        }
        return error;
    }

    private void save(Event event, EditEventInputData inputData) {
        final Event edited = event.withDetails(
                inputData.getTitle(),
                inputData.getDescription(),
                parseCapacity(inputData.getCapacityText()).orElseThrow(),
                toInstant(parseLocalStart(inputData.getStartsAtLocalText()).orElseThrow()));
        if (sameDetails(event, edited)) {
            outputBoundary.prepareSuccessView(outputFor(edited, 0, "Nothing changed."));
        }
        else {
            final EditAttemptResult result = dataAccess.updateAtomically(edited, clock.instant());
            final String problem = problemFor(result.getOutcome(), result.getJoinedCount());
            if (problem.isEmpty()) {
                final List<String> participants = result.getParticipantIds().stream()
                        .filter(id -> !edited.isOrganizer(id))
                        .collect(Collectors.toList());
                announce(edited, participants);
            }
            else {
                outputBoundary.prepareFailView(problem);
            }
        }
    }

    private void announce(Event edited, List<String> participants) {
        final boolean delivered = notifyParticipants(edited, participants);
        int notifiedCount = 0;
        if (delivered) {
            notifiedCount = participants.size();
        }
        outputBoundary.prepareSuccessView(outputFor(edited, notifiedCount,
                "Saved changes to " + edited.getTitle() + "."
                        + noticeSummary(participants.size(), delivered)));
    }

    /**
     * Sends the change notice.
     *
     * @param edited the saved event
     * @param participants students to tell, without the organizer
     * @return false only when there was someone to tell and the notice could not be sent
     */
    private boolean notifyParticipants(Event edited, List<String> participants) {
        boolean delivered = true;
        if (!participants.isEmpty()) {
            try {
                notifier.eventUpdated(edited, participants);
            }
            catch (IllegalStateException ex) {
                // The changes are already saved, so a missed notice is reported but does not undo them.
                delivered = false;
            }
        }
        return delivered;
    }

    /**
     * Gives the outcome that saving would have now, judged from the event as read.
     *
     * @param event event as read
     * @param now current instant
     * @return {@code UPDATED} when editing looks allowed, otherwise the reason it is not
     */
    private static Outcome stateOf(Event event, Instant now) {
        final Outcome state;
        if (event.isCancelled()) {
            state = Outcome.CANCELLED;
        }
        else if (event.hasStartedAt(now)) {
            state = Outcome.ALREADY_STARTED;
        }
        else {
            state = Outcome.UPDATED;
        }
        return state;
    }

    private static String problemFor(Outcome outcome, int joinedCount) {
        final String problem;
        if (outcome == Outcome.CANCELLED) {
            problem = CANCELLED;
        }
        else if (outcome == Outcome.ALREADY_STARTED) {
            problem = ALREADY_STARTED;
        }
        else if (outcome == Outcome.BELOW_JOINED) {
            problem = "Capacity cannot be lower than the " + joinedCount + " student(s) who already joined.";
        }
        else if (outcome == Outcome.EVENT_NOT_FOUND) {
            problem = NOT_FOUND;
        }
        else {
            problem = "";
        }
        return problem;
    }

    private static EditEventOutputData outputFor(Event edited, int notifiedCount, String message) {
        return new EditEventOutputData(edited.getEventId(), edited.getTitle(), edited.getCapacity(),
                edited.getStartsAt(), notifiedCount, message);
    }

    private static boolean sameDetails(Event before, Event after) {
        return before.getTitle().equals(after.getTitle())
                && before.getDescription().equals(after.getDescription())
                && before.getCapacity() == after.getCapacity()
                && before.getStartsAt().equals(after.getStartsAt());
    }

    private static String noticeSummary(int participantCount, boolean delivered) {
        final String summary;
        if (participantCount == 0) {
            summary = "";
        }
        else if (delivered) {
            summary = " " + participantCount + " participant(s) will be notified.";
        }
        else {
            summary = " Could not notify the " + participantCount
                    + " participant(s), so please let them know directly.";
        }
        return summary;
    }

    /**
     * Parses the capacity text and checks it against the {@link Event} limits.
     *
     * @param capacityText raw capacity text
     * @return the capacity, or empty if it is not a whole number in range
     */
    private static Optional<Integer> parseCapacity(String capacityText) {
        Optional<Integer> result;
        try {
            final int capacity = Integer.parseInt(capacityText.trim());
            if (capacity >= Event.MIN_CAPACITY && capacity <= Event.MAX_CAPACITY) {
                result = Optional.of(capacity);
            }
            else {
                result = Optional.empty();
            }
        }
        catch (NumberFormatException ex) {
            result = Optional.empty();
        }
        return result;
    }

    private static Optional<LocalDateTime> parseLocalStart(String startsAtLocalText) {
        Optional<LocalDateTime> result;
        try {
            result = Optional.of(LocalDateTime.parse(startsAtLocalText.trim(), START_TIME_FORMATTER));
        }
        catch (DateTimeParseException ex) {
            result = Optional.empty();
        }
        return result;
    }

    private boolean isSkippedByClockChange(LocalDateTime local) {
        return zoneId.getRules().getValidOffsets(local).isEmpty();
    }

    private Instant toInstant(LocalDateTime local) {
        return local.atZone(zoneId).toInstant();
    }
}
