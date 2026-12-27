package gui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.util.ArrayList;

/**
 * VIEW: the scrollable display (the "third area" of the main window). Listings, previews,
 * reports and error messages all appear in the JTextArea; a one-line status label below it
 * always shows the outcome of the last action. This panel holds no model data.
 */
public class OutputPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final Color ERROR_COLOUR = new Color(180, 0, 0);
    private static final Color OK_COLOUR = new Color(0, 100, 0);

    private final JTextArea textArea = new JTextArea(24, 40);
    private final JLabel statusLabel = new JLabel(" ");
    private final JButton clearButton = new JButton("Clear Display");

    /** Progress lines of the response simulations; re-shown below every result (EDT only). */
    private static final int MAX_LOG_LINES = 30;
    private final ArrayList<String> activityLog = new ArrayList<String>();

    public OutputPanel() {
        setLayout(new BorderLayout(4, 4));
        setBorder(BorderFactory.createTitledBorder("Results, reports and messages"));

        textArea.setEditable(false);
        textArea.setLineWrap(true);
        textArea.setWrapStyleWord(true);
        textArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        add(new JScrollPane(textArea), BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout(6, 0));
        south.add(statusLabel, BorderLayout.CENTER);
        south.add(clearButton, BorderLayout.EAST);
        add(south, BorderLayout.SOUTH);
    }

    /** Replaces the displayed text with a heading followed by the body, scrolled to the top. */
    public void show(String heading, String body) {
        StringBuilder sb = new StringBuilder("===== " + heading + " =====\n" + body);
        if (!activityLog.isEmpty()) {
            // A normal view / report must not erase the progress of running simulations.
            sb.append("\n----- RESPONSE ACTIVITY -----\n");
            for (String line : activityLog) sb.append(line).append('\n');
        }
        textArea.setText(sb.toString());
        textArea.setCaretPosition(0);
    }

    /**
     * Adds one line at the end of the display and scrolls to it, so the progress messages of
     * background response simulations accumulate like a log. Like every Swing method it must
     * be called on the event-dispatch thread.
     */
    public void append(String line) {
        activityLog.add(line);
        if (activityLog.size() > MAX_LOG_LINES) activityLog.remove(0);
        textArea.append(line + "\n");
        textArea.setCaretPosition(textArea.getDocument().getLength());
    }

    public void clear() {
        textArea.setText("");
        activityLog.clear();
        setStatus("Display cleared.", false);
    }

    public void setStatus(String message, boolean error) {
        statusLabel.setForeground(error ? ERROR_COLOUR : OK_COLOUR);
        statusLabel.setText(message);
        statusLabel.setToolTipText(message);
    }

    public JButton getClearButton() { return clearButton; }
    public String getText() { return textArea.getText(); }
}
