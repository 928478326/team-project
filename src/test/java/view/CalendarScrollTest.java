package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.SwingTestSupport.awaitControl;
import static view.SwingTestSupport.onEdt;

import java.awt.GraphicsEnvironment;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.time.YearMonth;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.JFrame;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/** Real wheel input moves through weeks, then across the December/January boundary in both directions. */
class CalendarScrollTest {
    @Test
    void wheelMovesContinuouslyAcrossYears() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
        final YearMonth december = YearMonth.of(2026, 12);
        final var visible = new AtomicReference<>(december);
        final var scroll = onEdt(() -> new CalendarScroll(row -> { }, visible::set));
        final var frame = onEdt(() -> {
            final var window = new JFrame();
            window.add(scroll);
            window.setSize(700, 440);
            window.setLocation(-2000, 0);
            scroll.reset(december, december.atDay(1));
            window.setVisible(true);
            return window;
        });
        try {
            final int start = onEdt(() -> scroll.getViewport().getViewPosition().y);
            wheel(scroll, 1);
            assertTrue(onEdt(() -> scroll.getViewport().getViewPosition().y) > start);
            assertEquals(december, visible.get());
            for (int index = 0; index < 7; index++) {
                wheel(scroll, 1);
            }
            awaitControl(() -> december.plusMonths(1).equals(visible.get()));
            for (int index = 0; index < 8; index++) {
                wheel(scroll, -1);
            }
            awaitControl(() -> december.equals(visible.get()));
        }
        finally {
            onEdt(() -> {
                frame.dispose();
                return null;
            });
        }
    }

    private static void wheel(CalendarScroll scroll, int direction) throws Exception {
        onEdt(() -> {
            scroll.dispatchEvent(new MouseWheelEvent(scroll, MouseEvent.MOUSE_WHEEL, System.currentTimeMillis(),
                    0, 20, 20, 0, false, MouseWheelEvent.WHEEL_UNIT_SCROLL, 3, direction));
            return null;
        });
    }
}
