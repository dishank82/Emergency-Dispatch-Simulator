package simulation;

/**
 * Callback interface through which a background {@link IncidentResponseTask} reports what it is
 * doing. It lets the task stay completely free of Swing: the task only says "this happened",
 * and the GUI layer (controller.SwingResponseObserver) decides how to show it.
 *
 * IMPORTANT: every method is called on the BACKGROUND thread, never on the Swing
 * event-dispatch thread. An implementation that touches Swing components must therefore hand
 * the work over with SwingUtilities.invokeLater(...).
 */
public interface ResponseObserver {

    /** The response thread has begun handling the incident (run() step 1). */
    void started(String incidentId, String unitId, long delayMillis);

    /** The simulated handling period is in progress (run() step 2). */
    void handling(String incidentId);

    /** DispatchManager.resolveIncident succeeded: incident RESOLVED, unit available again. */
    void resolved(String incidentId, String unitId);

    /** The sleeping thread was interrupted; the incident was NOT resolved and stays ASSIGNED. */
    void interrupted(String incidentId, String unitId);

    /** The model refused or failed to resolve the incident (a recoverable error). */
    void failed(String incidentId, String unitId, String reason);
}
