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

/**
 * Interactor implementing the Edit Event use case.
 *
 * <p>The organizer can change the title, description, capacity and start time until the event
 * starts. The fields follow the same rules as publishing, the capacity cannot drop below the number
 * of students who already joined, and participants are told about the change. Saving the same
 * details again changes nothing and sends no notice.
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
     * Checks who is asking, whether the event can still change, and then the form fields.
     *
     * @param event event to edit
     * @param inputData edited form fields
     * @return user-facing problem, or an empty string when the edit is allowed
     */
    private String check(Event event, EditEventInputData inputData) {
        final String problem;
        if (!event.isOrganizer(inputData.getUserId())) {
            problem = "Only the organizer can edit this event.";
        }
        else if (event.isCancelled()) {
            problem = "A cancelled event cannot be edited.";
        }
        else if (event.hasStartedAt(clock.instant())) {
            problem = "This event has already started, so it can no longer be edited.";
        }
        else {
            problem = validateFields(event, inputData);
        }
        return problem;
    }

    private String validateFields(Event event, EditEventInputData inputData) {
        String error = "";
        if (inputData.getTitle().isBlank()) {
            error = "Enter an event title.";
        }
        if (error.isEmpty()) {
            error = validateCapacity(event, inputData.getCapacityText());
        }
        if (error.isEmpty()) {
            error = validateStartTime(inputData.getStartsAtLocalText());
        }
        return error;
    }

    private String validateCapacity(Event event, String capacityText) {
        final Optional<Integer> capacity = parseCapacity(capacityText);
        final String error;
        if (capacity.isEmpty()) {
            error = "Capacity must be a whole number from " + Event.MIN_CAPACITY
                    + " to " + Event.MAX_CAPACITY + ".";
        }
        else {
            final int joined = dataAccess.countParticipants(event.getEventId());
            if (capacity.get() < joined) {
                error = "Capacity cannot be lower than the " + joined + " student(s) who already joined.";
            }
            else {
                error = "";
            }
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
            final List<String> participants = dataAccess.findParticipantIds(event.getEventId()).stream()
                    .filter(id -> !event.isOrganizer(id))
                    .collect(Collectors.toList());
            dataAccess.updateEvent(edited);
            notifyParticipants(edited, participants);
            outputBoundary.prepareSuccessView(outputFor(edited, participants.size(),
                    "Saved changes to " + edited.getTitle() + "." + noticeSummary(participants.size())));
        }
    }

    private void notifyParticipants(Event edited, List<String> participants) {
        if (!participants.isEmpty()) {
            try {
                notifier.eventUpdated(edited, participants);
            }
            catch (IllegalStateException ex) {
                // The changes are already saved, so a missed notice must not report the edit as failed.
            }
        }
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

    private static String noticeSummary(int participantCount) {
        final String summary;
        if (participantCount == 0) {
            summary = "";
        }
        else {
            summary = " " + participantCount + " participant(s) will be notified.";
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
