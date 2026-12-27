package gui;

import dispatch.DispatchManager;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;

/**
 * Custom AWT drawing component: a three-bar summary of the current system state
 * (Available Units, Busy Units, Open Incidents).
 *
 * The component keeps NO copy of the figures. Each time Swing asks it to paint, it asks the
 * DispatchManager for the current numbers, so it can never disagree with the model.
 * After any operation that changes the model the controller calls {@link #refresh()}, which
 * schedules a repaint.
 */
public class StatusChartPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final String[] LABELS = { "Available Units", "Busy Units", "Open Incidents" };
    private static final Color[] COLOURS = {
            new Color(46, 160, 67),     // available - green
            new Color(235, 140, 20),    // busy      - orange
            new Color(200, 50, 50)      // open      - red
    };

    private final transient DispatchManager model;

    public StatusChartPanel(DispatchManager model) {
        this.model = model;
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createTitledBorder("System status"));
        setPreferredSize(new Dimension(250, 190));
    }

    /** Called by the controller after every operation that may have changed the model. */
    public void refresh() { repaint(); }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);                       // paints the background
        Graphics2D g2 = (Graphics2D) g.create();       // work on a copy so g stays untouched
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            drawChart(g2);
        } finally {
            g2.dispose();
        }
    }

    private void drawChart(Graphics2D g2) {
        // Figures come straight from the model every time the component is painted.
        // getStatusCounts() returns all three figures as one consistent snapshot taken inside the
        // model, so a response thread cannot change the model between two reads and the view
        // needs to know nothing about the model's locking.
        int[] values = model.getStatusCounts();

        int max = 1;
        for (int v : values) max = Math.max(max, v);

        int left = 15, right = 15, top = 36, bottom = 38;
        int width = getWidth() - left - right;
        int height = getHeight() - top - bottom;
        if (width <= 0 || height <= 0) return;

        int slot = width / values.length;
        int barWidth = slot * 2 / 3;

        g2.setFont(getFont().deriveFont(Font.PLAIN, 12f));
        FontMetrics fm = g2.getFontMetrics();

        // Baseline
        g2.setColor(Color.GRAY);
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawLine(left, top + height, left + width, top + height);

        for (int i = 0; i < values.length; i++) {
            int barHeight = (int) Math.round((double) values[i] / max * (height - 16));
            int x = left + i * slot + (slot - barWidth) / 2;
            int y = top + height - barHeight;

            g2.setColor(COLOURS[i]);
            g2.fill(new Rectangle2D.Double(x, y, barWidth, barHeight));

            g2.setColor(Color.DARK_GRAY);
            String number = String.valueOf(values[i]);
            g2.drawString(number, x + (barWidth - fm.stringWidth(number)) / 2, y - 4);

            String label = LABELS[i];
            g2.drawString(label, left + i * slot + (slot - fm.stringWidth(label)) / 2,
                    top + height + fm.getAscent() + 6);
        }
    }
}
