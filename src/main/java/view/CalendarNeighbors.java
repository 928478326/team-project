package view;

import java.time.YearMonth;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiFunction;

import javax.swing.SwingUtilities;

import interface_adapter.calendar.CalendarState;

/** Fills neighboring pages off the EDT, coalescing scrolls and discarding obsolete student or month results. */
final class CalendarNeighbors {
    private final CalendarScroll months;
    private final AtomicInteger generation = new AtomicInteger();
    private BiFunction<String, YearMonth, CalendarState> reader;
    private boolean loading;
    private Runnable pending;

    CalendarNeighbors(CalendarScroll months) {
        this.months = months;
    }

    void setReader(BiFunction<String, YearMonth, CalendarState> source) {
        reader = source;
    }

    void cancel() {
        generation.incrementAndGet();
        pending = null;
    }

    void load(YearMonth month, String owner) {
        cancel();
        if (loading) {
            pending = () -> load(month, owner);
        }
        else if (reader != null) {
            loading = true;
            final int request = generation.get();
            CompletableFuture.runAsync(() -> {
                read(month.plusMonths(1), request, owner);
                read(month.minusMonths(1), request, owner);
            }).whenComplete((ignored, failure) -> SwingUtilities.invokeLater(this::finish));
        }
    }

    private void read(YearMonth month, int request, String owner) {
        if (request == generation.get()) {
            final CalendarState data = reader.apply(owner, month);
            SwingUtilities.invokeLater(() -> {
                if (request == generation.get() && owner.equals(data.getOwnerUserId())
                        && data.getErrorMessage().isEmpty()) {
                    months.render(month, data.getEvents(), data.getHolidays());
                }
            });
        }
    }

    private void finish() {
        loading = false;
        if (pending != null) {
            pending.run();
        }
    }
}
