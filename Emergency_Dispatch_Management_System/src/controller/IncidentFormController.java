package controller;

import dispatch.DispatchManager;
import gui.IncidentFormPanel;
import gui.IncidentType;
import incidents.FireIncident;
import incidents.Incident;
import incidents.InfrastructureIncident;
import incidents.MedicalIncident;
import incidents.SearchIncident;
import incidents.SecurityIncident;

import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/**
 * CONTROLLER for the "Report Incident" form.
 *
 *   ReportIncidentListener  Report button -> validate, build the Incident subclass, model.addIncident()
 *   IncidentTypeListener    combo box     -> change captions of the type-specific inputs
 *   SeverityListener        JSlider       -> show the chosen severity beside the slider
 *   ClearFormListener       Clear button
 */
public class IncidentFormController {

    private final DispatchManager model;
    private final IncidentFormPanel form;
    private final Feedback feedback;

    public IncidentFormController(DispatchManager model, IncidentFormPanel form, Feedback feedback) {
        this.model = model;
        this.form = form;
        this.feedback = feedback;
    }

    public void attach() {
        form.getReportButton().addActionListener(new ReportIncidentListener());
        form.getClearButton().addActionListener(new ClearFormListener());
        form.getTypeCombo().addActionListener(new IncidentTypeListener());
        form.getSeveritySlider().addChangeListener(new SeverityListener());
    }

    private class ReportIncidentListener extends SafeAction {
        ReportIncidentListener() { super(feedback); }

        @Override
        void perform() {
            Incident incident = buildIncident();
            model.addIncident(incident);               // the model rejects duplicate IDs
            feedback.stateChanged();
            form.clearForm();
            feedback.result("Incident reported", incident.displayInfo() + "\n",
                    "Reported " + incident.getId() + " (requires " + incident.getRequiredCapability()
                            + ", priority weight " + incident.getPriorityWeight() + ").");
        }
    }

    /** Reads the form and constructs the matching Incident subclass (object creation only). */
    private Incident buildIncident() {
        String id = InputParser.text(form.getIdField(), "Incident ID");
        String description = InputParser.text(form.getDescriptionField(), "Description");
        double distance = InputParser.decimal(form.getDistanceField(), "Distance from base");
        int severity = form.getSeveritySlider().getValue();
        IncidentType type = form.getSelectedType();

        switch (type) {
            case MEDICAL:
                return new MedicalIncident(id, description, distance, severity,
                        InputParser.integer(form.getFieldA(), type.getCaptionA()),
                        InputParser.integer(form.getFieldB(), type.getCaptionB()));
            case FIRE:
                return new FireIncident(id, description, distance, severity,
                        InputParser.decimal(form.getFieldA(), type.getCaptionA()),
                        form.getFlagCheckBox().isSelected());
            case INFRASTRUCTURE:
                return new InfrastructureIncident(id, description, distance, severity,
                        InputParser.integer(form.getFieldA(), type.getCaptionA()),
                        form.getFlagCheckBox().isSelected());
            case SEARCH:
                return new SearchIncident(id, description, distance, severity,
                        InputParser.integer(form.getFieldA(), type.getCaptionA()),
                        InputParser.decimal(form.getFieldB(), type.getCaptionB()));
            case SECURITY:
                return new SecurityIncident(id, description, distance, severity,
                        InputParser.integer(form.getFieldA(), type.getCaptionA()),
                        InputParser.integer(form.getFieldB(), type.getCaptionB()));
            default:
                return new Incident(id, description, distance, severity);
        }
    }

    private class IncidentTypeListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            form.applyType(form.getSelectedType());
        }
    }

    private class SeverityListener implements ChangeListener {
        @Override
        public void stateChanged(ChangeEvent event) {
            form.showSeverity(form.getSeveritySlider().getValue());
        }
    }

    private class ClearFormListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) { form.clearForm(); }
    }
}
