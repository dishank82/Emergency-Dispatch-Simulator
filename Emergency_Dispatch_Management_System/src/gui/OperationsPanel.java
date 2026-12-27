package gui;

import incidents.Incident;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;

/**
 * VIEW: inspection and dispatch controls (the "second area" of the main window).
 *
 *   - buttons that display units / incidents / available units
 *   - OPEN / ASSIGNED / RESOLVED radio buttons (one ButtonGroup) for the status filter
 *   - incident-ID field with Preview Dispatch, Dispatch, Resolve and (Assignment 4) Start Response
 *     buttons, plus a label listing the incidents being handled by a response thread right now
 *   - System Report and Unserviceable Incidents buttons
 */
public class OperationsPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final JButton allUnitsButton = new JButton("All Units");
    private final JButton allIncidentsButton = new JButton("All Incidents");
    private final JButton availableUnitsButton = new JButton("Available Units");

    private final JRadioButton openRadio = new JRadioButton(Incident.OPEN, true);
    private final JRadioButton assignedRadio = new JRadioButton(Incident.ASSIGNED);
    private final JRadioButton resolvedRadio = new JRadioButton(Incident.RESOLVED);
    private final ButtonGroup statusGroup = new ButtonGroup();
    private final JButton showByStatusButton = new JButton("Show Incidents With Status");

    private final JTextField incidentIdField = new JTextField(7);
    private final JButton previewButton = new JButton("Preview Dispatch");
    private final JButton dispatchButton = new JButton("Dispatch Incident");
    private final JButton resolveButton = new JButton("Resolve Incident");
    // Assignment 4: starts the background response simulation of an ASSIGNED incident
    private final JButton startResponseButton = new JButton("Start Response");
    private final JLabel activeResponsesLabel = new JLabel("Active responses: none");

    private final JButton reportButton = new JButton("System Report");
    private final JButton unserviceableButton = new JButton("Unserviceable Incidents");

    public OperationsPanel() {
        // BoxLayout (vertical) rather than GridLayout(0, 1): GridLayout makes every row as
        // tall as its tallest row, which wasted about 150 px of height in this column.
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));

        statusGroup.add(openRadio);
        statusGroup.add(assignedRadio);
        statusGroup.add(resolvedRadio);
        openRadio.setActionCommand(Incident.OPEN);
        assignedRadio.setActionCommand(Incident.ASSIGNED);
        resolvedRadio.setActionCommand(Incident.RESOLVED);

        add(buildViewPanel());
        add(Box.createVerticalStrut(6));
        add(buildStatusPanel());
        add(Box.createVerticalStrut(6));
        add(buildDispatchPanel());
        add(Box.createVerticalStrut(6));
        add(buildReportPanel());
    }

    /**
     * One button per row. Side by side, the three captions made this column about 500 px
     * wide on its own, which left too little room for the results panel in the middle.
     */
    private JPanel buildViewPanel() {
        JPanel panel = new JPanel(new GridLayout(0, 1, 0, 4));
        panel.setBorder(BorderFactory.createTitledBorder("View current state"));
        panel.add(allUnitsButton);
        panel.add(allIncidentsButton);
        panel.add(availableUnitsButton);
        return panel;
    }

    private JPanel buildStatusPanel() {
        JPanel radios = new JPanel(new GridLayout(0, 2, 4, 0));
        radios.add(openRadio);
        radios.add(assignedRadio);
        radios.add(resolvedRadio);

        JPanel panel = new JPanel(new BorderLayout(0, 4));
        panel.setBorder(BorderFactory.createTitledBorder("Incident status filter"));
        panel.add(radios, BorderLayout.CENTER);
        panel.add(showByStatusButton, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildDispatchPanel() {
        JPanel idRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        idRow.add(new JLabel("Incident ID"));
        idRow.add(incidentIdField);

        // One button per row: the three captions are long, and side by side they would make
        // this column (and therefore the whole window) far too wide.
        JPanel buttons = new JPanel(new GridLayout(0, 1, 0, 4));
        buttons.add(previewButton);
        buttons.add(dispatchButton);
        buttons.add(resolveButton);
        buttons.add(startResponseButton);

        JPanel panel = new JPanel(new BorderLayout(0, 4));
        panel.setBorder(BorderFactory.createTitledBorder("Dispatch and resolution"));
        panel.add(idRow, BorderLayout.NORTH);
        panel.add(buttons, BorderLayout.CENTER);
        panel.add(activeResponsesLabel, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildReportPanel() {
        JPanel panel = new JPanel(new GridLayout(0, 1, 0, 4));
        panel.setBorder(BorderFactory.createTitledBorder("Reports"));
        panel.add(reportButton);
        panel.add(unserviceableButton);
        return panel;
    }

    /** The status chosen with the radio buttons: OPEN, ASSIGNED or RESOLVED. */
    public String getSelectedStatus() { return statusGroup.getSelection().getActionCommand(); }

    public JButton getAllUnitsButton() { return allUnitsButton; }
    public JButton getAllIncidentsButton() { return allIncidentsButton; }
    public JButton getAvailableUnitsButton() { return availableUnitsButton; }
    public JRadioButton getOpenRadio() { return openRadio; }
    public JRadioButton getAssignedRadio() { return assignedRadio; }
    public JRadioButton getResolvedRadio() { return resolvedRadio; }
    public JButton getShowByStatusButton() { return showByStatusButton; }
    public JTextField getIncidentIdField() { return incidentIdField; }
    public JButton getPreviewButton() { return previewButton; }
    public JButton getDispatchButton() { return dispatchButton; }
    public JButton getResolveButton() { return resolveButton; }
    public JButton getStartResponseButton() { return startResponseButton; }

    /** Shows which incidents are being handled by a response thread (call on the EDT only). */
    public void setActiveResponses(java.util.List<String> incidentIds) {
        activeResponsesLabel.setText(incidentIds.isEmpty()
                ? "Active responses: none"
                : "Active responses (" + incidentIds.size() + "): " + String.join(", ", incidentIds));
    }
    public JButton getReportButton() { return reportButton; }
    public JButton getUnserviceableButton() { return unserviceableButton; }
}
