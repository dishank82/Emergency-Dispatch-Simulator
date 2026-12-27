package simulation;

import dispatch.DispatchManager;

/**
 * The background work performed while a response unit handles an assigned incident
 * (Assignment 4). One IncidentResponseTask object = one response simulation of one incident.
 *
 * The task knows only WHICH DispatchManager it belongs to, WHICH incident it handles and
 * HOW LONG to wait. It owns no unit / incident state and contains no dispatch or resolution
 * rules: the dispatch decision was already taken by DispatchManager.dispatchBestUnit(), and the
 * resolution is delegated to the existing DispatchManager.resolveIncident().
 *
 * It is started from the GUI as:   new Thread(task).start();   (never task.run()).
 *
 * Simulated delay rule:   delay = 3000 ms + 500 ms x severity   (severity 1..5 -> 3.5 .. 5.5 s)
 */
public class IncidentResponseTask implements Runnable {

    public static final long BASE_DELAY_MILLIS = 3000;
    public static final long DELAY_PER_SEVERITY_MILLIS = 500;

    private final DispatchManager model;
    private final String incidentId;
    private final String unitId;
    private final long delayMillis;
    private final ActiveResponseRegistry registry;
    private final ResponseObserver observer;

    /** Delay derived from the severity of the incident (the rule documented in the README). */
    public IncidentResponseTask(DispatchManager model, String incidentId, String unitId,
                                ActiveResponseRegistry registry, ResponseObserver observer) {
        this(model, incidentId, unitId, registry, observer,
                delayForSeverity(model.getIncidentSeverity(incidentId)));
    }

    /** Explicit delay; used by the automated tests so that they run quickly. */
    public IncidentResponseTask(DispatchManager model, String incidentId, String unitId,
                                ActiveResponseRegistry registry, ResponseObserver observer,
                                long delayMillis) {
        this.model = model;
        this.incidentId = incidentId;
        this.unitId = unitId;
        this.registry = registry;
        this.observer = observer;
        this.delayMillis = delayMillis;
    }

    public static long delayForSeverity(int severity) {
        return BASE_DELAY_MILLIS + DELAY_PER_SEVERITY_MILLIS * severity;
    }

    public long getDelayMillis() { return delayMillis; }

    /**
     * 1. indicate that handling has started; 2. wait (Thread.sleep) for the simulated handling
     * period; 3. resolve the incident through the existing model; 4. report the outcome so that
     * the GUI layer can schedule a refresh on the Swing event-dispatch thread.
     */
    @Override
    public void run() {
        boolean resolved = false;
        boolean wasInterrupted = false;
        String failure = null;
        try {
            observer.started(incidentId, unitId, delayMillis);          // step 1
            observer.handling(incidentId);
            Thread.sleep(delayMillis);                                  // step 2 (background thread only)
            model.resolveIncident(incidentId);                          // step 3 (synchronized in the model)
            resolved = true;
        } catch (InterruptedException e) {
            // Somebody interrupted the sleeping thread. Restore the interrupt status and do NOT
            // resolve: the incident stays ASSIGNED and the unit stays busy, i.e. the model is
            // left consistent and the response can simply be started again.
            Thread.currentThread().interrupt();
            wasInterrupted = true;
        } catch (RuntimeException e) {
            // Recoverable model error (e.g. resources missing): report it, never crash the app.
            failure = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
        } finally {
            registry.release(incidentId);                               // no longer an active response
        }

        // step 4: tell the GUI layer; it transfers the refresh to the event-dispatch thread.
        if (resolved)             observer.resolved(incidentId, unitId);
        else if (wasInterrupted)  observer.interrupted(incidentId, unitId);
        else                      observer.failed(incidentId, unitId, failure);
    }
}
