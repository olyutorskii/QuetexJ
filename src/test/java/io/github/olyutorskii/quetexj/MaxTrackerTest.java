package io.github.olyutorskii.quetexj;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.EventQueue;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import javax.swing.BoundedRangeModel;
import javax.swing.DefaultBoundedRangeModel;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.plaf.basic.BasicArrowButton;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.BasicScrollPaneUI;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class MaxTrackerTest {

    @Test
    void wheelScrollStopsTracking() throws Exception {
        EventQueue.invokeAndWait(() -> {
            JPanel view = new JPanel();
            view.setPreferredSize(new Dimension(100, 600));
            JScrollPane pane = new JScrollPane(view);
            pane.setUI(new BasicScrollPaneUI());
            pane.setSize(200, 200);
            pane.doLayout();
            pane.getViewport().doLayout();

            JScrollBar bar = pane.getVerticalScrollBar();
            MaxTracker tracker = new MaxTracker(bar.getModel());
            tracker.setTrackingMode(true);
            int bottom = bar.getValue();

            // A model updated by application code during the same wheel event.
            BoundedRangeModel other = new DefaultBoundedRangeModel(0, 10, 0, 100);
            MaxTracker second = new MaxTracker(other);
            second.setTrackingMode(true);
            bar.getModel().addChangeListener(event -> other.setValue(20));

            pane.dispatchEvent(new MouseWheelEvent(pane,
                    MouseEvent.MOUSE_WHEEL, 0, 0, 10, 10, 0, false,
                    MouseWheelEvent.WHEEL_UNIT_SCROLL, 1, -1));

            Assertions.assertFalse(tracker.isTrackingMode());
            Assertions.assertTrue(bar.getValue() < bottom);
            Assertions.assertTrue(second.isTrackingMode());
            Assertions.assertEquals(90, other.getValue());

            // Re-enabling tracking during the same dispatch must stick.
            tracker.setTrackingMode(true);
            bar.setValue(bottom - 1);
            Assertions.assertTrue(tracker.isTrackingMode());
            Assertions.assertEquals(bottom, bar.getValue());
        });
    }

    @Test
    void arrowButtonStopsTracking() throws Exception {
        EventQueue.invokeAndWait(() -> {
            JScrollBar bar = new JScrollBar();
            bar.setUI(new BasicScrollBarUI());
            bar.setSize(20, 200);
            bar.doLayout();
            MaxTracker tracker = new MaxTracker(bar.getModel());
            tracker.setTrackingMode(true);
            int bottom = bar.getValue();

            for (Component button : bar.getComponents()) {
                if (!(button instanceof BasicArrowButton)) continue;
                BasicArrowButton arrow = (BasicArrowButton) button;
                if (arrow.getDirection() != SwingConstants.NORTH) continue;
                arrow.dispatchEvent(new MouseEvent(arrow,
                        MouseEvent.MOUSE_PRESSED, 0, InputEvent.BUTTON1_DOWN_MASK,
                        1, 1, 1, false, MouseEvent.BUTTON1));
                arrow.dispatchEvent(new MouseEvent(arrow,
                        MouseEvent.MOUSE_RELEASED, 0, 0,
                        1, 1, 1, false, MouseEvent.BUTTON1));
            }

            Assertions.assertFalse(tracker.isTrackingMode());
            Assertions.assertTrue(bar.getValue() < bottom);
        });
    }

    @Test
    void modelUpdatesKeepTrackingAndDraggingStillTogglesIt() throws Exception {
        EventQueue.invokeAndWait(() -> {
            BoundedRangeModel range = new DefaultBoundedRangeModel(0, 10, 0, 100);
            MaxTracker tracker = new MaxTracker(range);
            tracker.setTrackingMode(true);
            range.setMaximum(120);
            Assertions.assertEquals(110, range.getValue());
            range.setRangeProperties(80, 20, 0, 120, false);
            range.setValue(60);
            Assertions.assertTrue(tracker.isTrackingMode());
            Assertions.assertEquals(100, range.getValue());

            range.setValueIsAdjusting(true);
            range.setValue(70);
            Assertions.assertFalse(tracker.isTrackingMode());
            range.setValue(100);
            range.setValueIsAdjusting(false);
            Assertions.assertTrue(tracker.isTrackingMode());
        });
    }
}
