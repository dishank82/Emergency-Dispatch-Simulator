package controller;

import dispatch.DispatchManager;
import gui.OperationsPanel;

import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;

/**
 * CONTROLLER for the "View current state" buttons and the incident-status radio buttons.
 * Every listener just asks the DispatchManager for text built from its collections and puts
 * that text on the display; nothing is copied or cached here.
 */
public class ViewController {

    private final DispatchManager model;
    private final OperationsPanel panel;
    private final Feedback feedback;

    public ViewController(DispatchManager model, OperationsPanel panel, Feedback feedback) {
        this.model = model;
        this.panel = panel;
        this.feedback = feedback;
    }

    public void attach() {
        panel.getAllUnitsButton().addActionListener(new ShowAllUnitsListener());
        panel.getAllIncidentsButton().addActionListener(new ShowAllIncidentsListener());
        panel.getAvailableUnitsButton().addActionListener(new ShowAvailableUnitsListener());
        panel.getShowByStatusButton().addActionListener(new ShowByStatusListener());

        StatusRadioListener radioListener = new StatusRadioListener();
        panel.getOpenRadio().addItemListener(radioListener);
        panel.getAssignedRadio().addItemListener(radioListener);
        panel.getResolvedRadio().addItemListener(radioListener);
    }

    private class ShowAllUnitsListener extends SafeAction {
        ShowAllUnitsListener() { super(feedback); }

        @Override
        void perform() {
            feedback.result("All response units", model.getUnitsListing(),
                    "Showing all " + model.getUnitCount() + " response unit(s).");
        }
    }

    private class ShowAllIncidentsListener extends SafeAction {
        ShowAllIncidentsListener() { super(feedback); }

        @Override
        void perform() {
            feedback.result("All incidents", model.getIncidentsListing(),
                    "Showing all " + model.getIncidentCount() + " incident(s).");
        }
    }

    private class ShowAvailableUnitsListener extends SafeAction {
        ShowAvailableUnitsListener() { super(feedback); }

        @Override
        void perform() {
            feedback.result("Available response units", model.getAvailableUnitsListing(),
                    "Showing " + model.getAvailableUnits().size() + " available unit(s).");
        }
    }

    private class ShowByStatusListener extends SafeAction {
        ShowByStatusListener() { super(feedback); }

        @Override
        void perform() { showSelectedStatus(); }
    }

    /** Selecting a radio button immediately shows the incidents with that status. */
    private class StatusRadioListener implements ItemListener {
        @Override
        public void itemStateChanged(ItemEvent event) {
            if (event.getStateChange() != ItemEvent.SELECTED) return;   // ignore the DESELECTED event
            try {
                showSelectedStatus();
            } catch (RuntimeException e) {
                feedback.error(e);
            }
        }
    }

    private void showSelectedStatus() {
        String status = panel.getSelectedStatus();
        feedback.result("Incidents with status " + status, model.getIncidentsByStatusListing(status),
                model.getIncidentsByStatus(status).size() + " incident(s) with status " + status + ".");
    }
}
