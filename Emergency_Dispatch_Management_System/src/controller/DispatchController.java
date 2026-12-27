package controller;

import dispatch.DispatchManager;
import exceptions.InvalidOperationException;
import gui.OperationsPanel;
import simulation.ActiveResponseRegistry;
import units.ResponseUnit;

/**
 * CONTROLLER for Preview Dispatch, Dispatch Incident, Resolve Incident and the two report
 * buttons.  the incident ID is handed to the
 * DispatchManager, whose polymorphic code (canHandle / hasResourcesFor / calculateDispatchScore)
 * decides everything, and then refresh the display and the status chart.
 */
public class DispatchController {

    private final DispatchManager model;
    private final OperationsPanel panel;
    private final Feedback feedback;
    private final ActiveResponseRegistry registry;

    public DispatchController(DispatchManager model, OperationsPanel panel, Feedback feedback,
                              ActiveResponseRegistry registry) {
        this.model = model;
        this.panel = panel;
        this.feedback = feedback;
        this.registry = registry;
    }

    public void attach() {
        panel.getPreviewButton().addActionListener(new PreviewListener());
        panel.getDispatchButton().addActionListener(new DispatchListener());
        panel.getResolveButton().addActionListener(new ResolveListener());
        panel.getReportButton().addActionListener(new ReportListener());
        panel.getUnserviceableButton().addActionListener(new UnserviceableListener());
    }

    private String incidentId() {
        return InputParser.text(panel.getIncidentIdField(), "Incident ID");
    }

    /** After a state change: show the outcome, then the refreshed incidents and units. */
    private String refreshedState() {
        return "\n----- CURRENT INCIDENTS -----" + model.getIncidentsListing()
             + "\n----- CURRENT RESPONSE UNITS -----" + model.getUnitsListing();
    }

    private class PreviewListener extends SafeAction {
        PreviewListener() { super(feedback); }

        @Override
        void perform() {
            String id = incidentId();
            feedback.result("Dispatch preview for " + id, model.getDispatchPreview(id),
                    "Preview only - nothing was dispatched.");
        }
    }

    private class DispatchListener extends SafeAction {
        DispatchListener() { super(feedback); }

        @Override
        void perform() {
            String id = incidentId();
            ResponseUnit unit = model.dispatchBestUnit(id);
            feedback.stateChanged();
            String message = "Unit " + unit.getId() + " (" + unit.getName() + ") dispatched to incident " + id + ".";
            feedback.result("Dispatch result", message + "\n" + refreshedState(),
                    "Dispatched " + unit.getId() + " to " + id + ".");
        }
    }

    private class ResolveListener extends SafeAction {
        ResolveListener() { super(feedback); }

        @Override
        void perform() {
            String id = incidentId();
            // Assignment 4: an incident whose response thread is running is resolved BY that
            // thread when its simulated handling ends; resolving it by hand now would race with it.
            if (registry.isActive(id))
                throw new InvalidOperationException("Incident " + id + " is being handled by a running response "
                        + "simulation; it will be resolved automatically when the simulation finishes.");
            String unitId = model.getAssignedUnitId(id);       // read under the model's lock
            model.resolveIncident(id);
            feedback.stateChanged();
            String message = "Incident " + id + " resolved by unit " + unitId + ".";
            feedback.result("Resolution result", message + "\n" + refreshedState(),
                    "Resolved " + id + " (unit " + unitId + " is free).");
        }
    }

    private class ReportListener extends SafeAction {
        ReportListener() { super(feedback); }

        @Override
        void perform() {
            feedback.result("System report", model.generateReport(), "System report generated.");
        }
    }

    private class UnserviceableListener extends SafeAction {
        UnserviceableListener() { super(feedback); }

        @Override
        void perform() {
            feedback.result("Unserviceable incidents", model.getUnserviceableIncidentsListing(),
                    "Unserviceable incident check complete.");
        }
    }
}
