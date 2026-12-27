package controller;

import dispatch.DispatchManager;
import exceptions.InvalidOperationException;
import gui.OperationsPanel;
import simulation.ActiveResponseRegistry;
import simulation.IncidentResponseTask;
import simulation.ResponseObserver;

/**
 * CONTROLLER for the "Start Response" button (Assignment 4).
 *
 * Pressing the button does NOT dispatch anything and does NOT sleep. It
 *   1. reserves the incident in the registry (rejects a duplicate simulation),
 *   2. asks the model whether the incident is ASSIGNED (rejects OPEN / RESOLVED / unknown),
 *   3. creates the Runnable (IncidentResponseTask), creates a Thread and calls thread.start().
 * Everything else - the simulated delay and the call to DispatchManager.resolveIncident() -
 * happens afterwards on that background thread, so the event-dispatch thread returns at once
 * and the GUI stays responsive.
 */
public class ResponseSimulationController {

    private final DispatchManager model;
    private final OperationsPanel panel;
    private final Feedback feedback;
    private final ActiveResponseRegistry registry;
    private final ResponseObserver observer;

    public ResponseSimulationController(DispatchManager model, OperationsPanel panel,
                                        Feedback feedback, ActiveResponseRegistry registry) {
        this.model = model;
        this.panel = panel;
        this.feedback = feedback;
        this.registry = registry;
        this.observer = new SwingResponseObserver(model, panel, feedback, registry);
    }

    public void attach() {
        panel.getStartResponseButton().addActionListener(new StartResponseListener());
    }

    private class StartResponseListener extends SafeAction {
        StartResponseListener() { super(feedback); }

        @Override
        void perform() {
            String id = InputParser.text(panel.getIncidentIdField(), "Incident ID");

            // Atomic "already running? if not, mark as running": prevents duplicate threads.
            if (!registry.reserve(id))
                throw new InvalidOperationException("A response simulation for incident " + id
                        + " is already running; no second thread was started.");

            Thread thread;
            String unitId;
            try {
                unitId = model.requireAssignedForResponse(id);          // must be ASSIGNED (dispatched)
                Runnable task = new IncidentResponseTask(model, id, unitId, registry, observer);
                thread = new Thread(task, "response-" + id);            // a genuine Java thread
                thread.setDaemon(true);                                 // never keeps the JVM alive on exit
                registry.bind(id, thread);
            } catch (RuntimeException e) {
                registry.release(id);                                   // nothing was started: undo the reservation
                throw e;                                                // SafeAction shows it in the GUI
            }

            feedback.log("Incident " + id + " assigned to " + unitId + ".", false);
            try {
                thread.start();                                         // start(), NOT run(): runs in the new thread
            } catch (RuntimeException | OutOfMemoryError e) {
                // The JVM could not create the thread: nothing is running, so the incident must not
                // stay marked as "running" (it is still ASSIGNED and can be started again).
                registry.release(id);
                throw new InvalidOperationException("Could not start the response thread for incident "
                        + id + ": " + e);
            }
        }
    }
}
