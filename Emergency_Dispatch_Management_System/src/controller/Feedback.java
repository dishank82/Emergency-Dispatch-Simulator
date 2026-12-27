package controller;

import gui.OutputPanel;
import gui.StatusChartPanel;


public class Feedback {

    private final OutputPanel output;
    private final StatusChartPanel chart;

    public Feedback(OutputPanel output, StatusChartPanel chart) {
        this.output = output;
        this.chart = chart;
    }

    /** Shows a result in the text area and a one-line summary in the status label. */
    public void result(String heading, String body, String statusLine) {
        output.show(heading, body);
        output.setStatus(statusLine, false);
    }

    /** Shows a recoverable error; the application keeps running. */
    public void error(RuntimeException e) {
        String message = e.getMessage();
        if (message == null || message.trim().isEmpty()) message = e.getClass().getSimpleName();
        output.show("ERROR", message + "\n");
        output.setStatus("Error: " + message, true);
    }

    /** Appends one progress line to the display and shows it in the status line (EDT only). */
    public void log(String line, boolean error) {
        output.append(line);
        output.setStatus(line, error);
    }

    /** Must be called after anything that changes the model so the AWT component is redrawn. */
    public void stateChanged() { chart.refresh(); }
}
