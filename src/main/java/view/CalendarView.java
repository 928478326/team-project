package view;

import java.awt.BorderLayout;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.time.Clock;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import interface_adapter.SessionState;
import interface_adapter.SessionViewModel;
import interface_adapter.calendar.CalendarRosterLoader;
import interface_adapter.calendar.CalendarState;
import interface_adapter.calendar.CalendarState.CalendarEventRow;
import interface_adapter.calendar.CalendarViewModel;
import interface_adapter.calendar.ViewCalendarController;
import interface_adapter.social.SocialController;

/**
 * Personal Monthly Calendar Swing tab: displays joined events in Toronto local time,
 * Canadian/Ontario public holidays, and supports exporting to {@code .ics}.
 *
 * <p>Layout: month navigation and the export button on top, a Sunday-first month grid in the
 * middle, and a list of the month's events and holidays on the right.
 *
 * <p>Every load runs through a {@link SwingWorker} because it may call the remote holiday API;
 * the buttons are disabled meanwhile so only one request is in flight. When a different student
 * signs in, the previous student's request is abandoned: the controls unlock straight away and
 * only a state owned by the signed-in student is ever drawn.
 *
 * <p><b>Owner: Track B (Community &amp; Calendar Lead)</b>
 */
public final class CalendarView extends JPanel implements PropertyChangeListener {

    private static final int GAP = 8;

    private static final int OUTER_MARGIN = CampusStyle.PAD;

    /** A single space keeps an empty label at its normal height. */
    private static final String BLANK_LABEL = " ";
    private final CalendarViewModel viewModel;
    private final SessionViewModel sessionViewModel;

    private final CalendarToolbar toolbar = new CalendarToolbar(this::jump, () -> jump(currentMonth()),
            this::chooseFileAndExport);
    private final CalendarSidebar sidebar = new CalendarSidebar();
    private final JLabel zoneLabel = new JLabel(BLANK_LABEL);
    private final JLabel statusLabel = new JLabel(BLANK_LABEL);

    private ViewCalendarController viewCalendarController;
    private final CalendarScroll months = new CalendarScroll(this::openMonthEvent, this::select);
    private YearMonth selected;
    private YearMonth requestedMonth;
    private final Clock clock;
    private Consumer<String> manageActivity;
    private BiConsumer<String, String> feedback;
    private CalendarRosterLoader rosterSource;
    private SocialController social;
    private boolean loading;
    private boolean refreshPending;
    /** Bumped on every sign-in change so a request from the previous student cannot unlock the UI. */
    private int requestGeneration;
    /** The student the calendar is currently drawn for, or {@code ""} when signed out. */
    private String shownUserId = "";

    public CalendarView(CalendarViewModel viewModel, SessionViewModel sessionViewModel, Clock clock) {
        this.clock = clock;
        this.viewModel = Objects.requireNonNull(viewModel, "viewModel must not be null");
        this.sessionViewModel =
                Objects.requireNonNull(sessionViewModel, "sessionViewModel must not be null");
        this.viewModel.addPropertyChangeListener(this);
        this.sessionViewModel.addPropertyChangeListener(this);

        setLayout(new BorderLayout(GAP, GAP));
        setBorder(BorderFactory.createEmptyBorder(OUTER_MARGIN, OUTER_MARGIN, OUTER_MARGIN, OUTER_MARGIN));
        add(toolbar, BorderLayout.NORTH);
        add(months, BorderLayout.CENTER);
        add(sidebar, BorderLayout.EAST);
        add(buildStatusBar(), BorderLayout.SOUTH);

        final SessionState session = sessionViewModel.getState();
        if (session != null && session.isLoggedIn()) {
            shownUserId = session.getUserId();
        }
        clearMonth();
    }

    public String getViewName() {
        return viewModel.getViewName();
    }

    public void setViewCalendarController(ViewCalendarController viewCalendarController) {
        this.viewCalendarController = viewCalendarController;
    }

    /**
     * Connects month entries to their roster and activity management.
     * @param people roster query
     * @param manage opens the activity
     */
    public void setActivitySources(CalendarRosterLoader people, Consumer<String> manage) {
        rosterSource = people;
        manageActivity = manage;
    }

    /**
     * Supplies neighboring month snapshots for the scrolling calendar.
     * @param reader month query scoped to the signed-in student
     */
    public void setAdjacentReader(BiFunction<String, YearMonth, CalendarState> reader) {
        months.setAdjacentReader(reader);
    }

    public void setFeedbackAction(BiConsumer<String, String> action) {
        feedback = action;
    }

    /**
     * Enables public profile links in an activity roster.
     * @param controller public profile reader
     */
    public void enablePublicCards(SocialController controller) {
        social = controller;
    }

    /**
     * Reloads the displayed month. Triggered by {@link MainShellView} when this tab becomes visible.
     */
    public void refreshData() {
        final SessionState session = sessionViewModel.getState();
        onSessionChanged(session);
        if (loading) {
            refreshPending = true;
        }
        else {
            loadMonth(selected);
        }
    }

    private JPanel buildStatusBar() {
        final JPanel bar = new JPanel(new BorderLayout());
        zoneLabel.setForeground(CampusStyle.MUTED);
        bar.add(statusLabel, BorderLayout.WEST);
        bar.add(zoneLabel, BorderLayout.EAST);
        return bar;
    }

    private void jump(YearMonth month) {
        months.jump(month);
        select(month);
    }

    /**
     * Positions the calendar before navigation triggers its normal refresh.
     * @param month activity month in the calendar's display zone
     */
    public void prepareMonth(YearMonth month) {
        months.jump(month);
        displaySelection(month);
    }

    private void select(YearMonth month) {
        displaySelection(month);
        refreshData();
    }

    private void displaySelection(YearMonth month) {
        selected = month;
        toolbar.display(month);
        sidebar.loadingMonth();
    }

    private void loadMonth(YearMonth month) {
        final SessionState session = sessionViewModel.getState();
        onSessionChanged(session);
        if (session.isLoggedIn() && viewCalendarController != null && !loading) {
            requestedMonth = month;
            runInBackground("Loading " + CalendarMonthPicker.title(month) + "...",
                () -> viewCalendarController.loadMonth(session.getUserId(), month.getYear(), month.getMonthValue()));
        }
    }

    private void chooseFileAndExport() {
        final SessionState session = sessionViewModel.getState();
        final YearMonth month = displayedMonth();
        if (session.isLoggedIn() && viewCalendarController != null && !loading) {
            CalendarExportDialog.choose(this, month, CalendarMonthPicker.title(month)).ifPresent(path -> {
                runInBackground("Exporting...", () -> {
                    viewCalendarController.exportMonth(
                            session.getUserId(), month.getYear(), month.getMonthValue(), path);
                });
            });
        }
    }

    /**
     * Runs a controller call off the Event Dispatch Thread. The presenter's update reaches
     * {@link #propertyChange} on the worker thread and is re-posted to the EDT there.
     *
     * @param message status text shown while the request runs
     * @param controllerCall the controller call to run in the background
     */
    private void runInBackground(String message, Runnable controllerCall) {
        final int generation = requestGeneration;
        setLoading(true);
        showStatus(message, false);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                controllerCall.run();
                return null;
            }

            @Override
            protected void done() {
                if (generation == requestGeneration) {
                    setLoading(false);
                    if (refreshPending) {
                        refreshPending = false;
                        loadMonth(displayedMonth());
                    }
                }
            }
        }.execute();
    }

    private void setLoading(boolean value) {
        loading = value;
        toolbar.setLoading(value);
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        if (SwingUtilities.isEventDispatchThread()) {
            handleChange(evt);
        }
        else {
            SwingUtilities.invokeLater(() -> handleChange(evt));
        }
    }

    private void handleChange(PropertyChangeEvent evt) {
        if (evt.getSource() == sessionViewModel) {
            onSessionChanged((SessionState) evt.getNewValue());
        }
        else if (evt.getSource() == viewModel) {
            final CalendarState state = (CalendarState) evt.getNewValue();
            // Draw only a calendar that belongs to the student who is signed in right now.
            if (!shownUserId.isEmpty() && shownUserId.equals(state.getOwnerUserId())) {
                if (state.getErrorMessage().isBlank()) {
                    render(state);
                }
                else if (selected.equals(requestedMonth)) {
                    sidebar.reportError();
                    showStatus(state.getErrorMessage(), true);
                }
            }
        }
    }

    /**
     * Clears the calendar whenever the signed-in student changes (logout, or a different login).
     *
     * @param session the new session state
     */
    private void onSessionChanged(SessionState session) {
        final String userId;
        if (session != null && session.isLoggedIn()) {
            userId = session.getUserId();
        }
        else {
            userId = "";
        }
        if (!userId.equals(shownUserId)) {
            shownUserId = userId;
            requestGeneration++;
            refreshPending = false;
            viewModel.getState().setYear(currentMonth().getYear());
            viewModel.getState().setMonth(currentMonth().getMonthValue());
            setLoading(false);
            clearMonth();
        }
    }

    private void clearMonth() {
        selected = currentMonth();
        months.reset(selected, clock.instant().atZone(displayZone()).toLocalDate());
        toolbar.display(selected);
        sidebar.showMonth(selected, List.of(), List.of(), clock.instant(), this::openMonthEvent);
        zoneLabel.setText("Times shown in " + displayZone());
        showStatus("", false);
    }

    private void render(CalendarState state) {
        final YearMonth month = YearMonth.of(state.getYear(), state.getMonth());
        months.display(state);
        if (month.equals(selected)) {
            toolbar.display(selected);
            zoneLabel.setText("Times shown in " + state.getZoneLabel());
            sidebar.showMonth(month, state.getEvents(), state.getHolidays(), clock.instant(), this::openMonthEvent);
            showStatus(state.getStatusMessage(), false);
        }
    }

    private void openMonthEvent(CalendarEventRow row) {
        final String when = CalendarSidebar.activityTime(row.getStartsAt().atZone(displayZone()).toLocalDate(),
                row.getTimeText());
        if (rosterSource != null && !shownUserId.isEmpty() && shownUserId.equals(sessionViewModel.getState()
                .getUserId())) {
            final var detail = CalendarActivityPage.open(this, shownUserId, row.getEventId(), row.getTitle(), when,
                    social, rosterSource);
            final boolean future = row.getStartsAt().isAfter(clock.instant());
            if (future && manageActivity != null) {
                detail.setActivityAction("Manage activity", () -> manageActivity.accept(row.getEventId()));
            }
            else if (!future && feedback != null) {
                detail.setFeedbackAction(() -> feedback.accept(row.getEventId(), row.getTitle()));
            }
        }
    }

    private YearMonth currentMonth() {
        return YearMonth.now(clock.withZone(displayZone()));
    }

    private YearMonth displayedMonth() {
        return selected;
    }

    private ZoneId displayZone() {
        return viewModel.getState().getDisplayZone();
    }

    private void showStatus(String message, boolean error) {
        if (error) {
            statusLabel.setForeground(CampusStyle.ERROR);
        }
        else {
            statusLabel.setForeground(CampusStyle.MUTED);
        }
        if (message == null || message.isBlank()) {
            statusLabel.setText(BLANK_LABEL);
        }
        else {
            statusLabel.setText(message);
        }
    }
}
