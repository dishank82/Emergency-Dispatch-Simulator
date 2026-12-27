package controller;

import dispatch.DispatchManager;
import gui.OperationsPanel;
import simulation.ActiveResponseRegistry;
import simulation.ResponseObserver;

import javax.swing.SwingUtilities;

/**
 * Bridge between a background response thread and the Swing GUI.
 *
 * The methods of {@link ResponseObserver} are called on the BACKGROUND thread. Swing
 * components may only be touched on the event-dispatch thread, so every method below does
 * nothing except hand a small Runnable to SwingUtilities.invokeLater(...). The Runnable then
 * executes on the event-dispatch thread and refreshes the text display, the status line, the
 * "active responses" label and the AWT status chart from the (synchronized) model.
 */
class SwingResponseObserver implements ResponseObserver {

    private final DispatchManager model;
    private final OperationsPanel panel;
    private final Feedback feedback;
    private final ActiveResponseRegistry registry;

    SwingResponseObserver(DispatchManager model, OperationsPanel panel, Feedback feedback,
                          ActiveResponseRegistry registry) {
        this.model = model;
        this.panel = panel;
        this.feedback = feedback;
        this.registry = registry;
    }

    @Override
    public void started(final String incidentId, final String unitId, final long delayMillis) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                feedback.log("Response simulation for " + incidentId + " started (unit " + unitId
                        + ", about " + Math.round(delayMillis / 1000.0) + " s).", false);
                refreshActiveLabel();
            }
        });
    }

    @Override
    public void handling(final String incidentId) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() { feedback.log("Incident " + incidentId + " is being handled...", false); }
        });
    }

    @Override
    public void resolved(final String incidentId, final String unitId) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                feedback.log("Incident " + incidentId + " resolved.", false);
                feedback.log("   " + stateLine(incidentId, unitId), false);
                refreshAll();
            }
        });
    }

    @Override
    public void interrupted(final String incidentId, final String unitId) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                feedback.log("Response simulation for " + incidentId + " was interrupted; the incident was not resolved ("
                        + stateLine(incidentId, unitId) + "). It can be started again.", true);
                refreshAll();
            }
        });
    }

    @Override
    public void failed(final String incidentId, final String unitId, final String reason) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                feedback.log("Response simulation for " + incidentId + " failed: " + reason, true);
                refreshAll();
            }
        });
    }

    /** One line "I01 -> RESOLVED, U01 -> available, completed 1", read atomically inside the model. */
    private String stateLine(String incidentId, String unitId) {
        return model.getResponseStateLine(incidentId, unitId);
    }

    private void refreshActiveLabel() { panel.setActiveResponses(registry.activeIncidentIds()); }

    /** Refreshes the AWT status component and the active-response label. */
    private void refreshAll() {
        refreshActiveLabel();
        feedback.stateChanged();
    }
}
