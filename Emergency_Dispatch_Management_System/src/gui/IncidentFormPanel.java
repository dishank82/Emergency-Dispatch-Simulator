package gui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;

/**
 * VIEW: the "Report Incident" form. Severity is a JSlider (1-5); a boolean property of the
 * incident (hazardous material, critical service) is a JCheckBox. The captions and the
 * enabled state of the type-specific inputs change when another incident type is selected.
 */
public class IncidentFormPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final JTextField idField = new JTextField(7);
    private final JTextField descriptionField = new JTextField(7);
    private final JTextField distanceField = new JTextField(7);
    private final JComboBox<IncidentType> typeCombo = new JComboBox<IncidentType>(IncidentType.values());

    private final JSlider severitySlider = new JSlider(JSlider.HORIZONTAL, 1, 5, 3);
    private final JLabel severityValueLabel = new JLabel("3");

    private final JLabel captionA = new JLabel();
    private final JLabel captionB = new JLabel();
    private final JTextField fieldA = new JTextField(7);
    private final JTextField fieldB = new JTextField(7);
    private final JCheckBox flagCheckBox = new JCheckBox();

    private final JButton reportButton = new JButton("Report Incident");
    private final JButton clearButton = new JButton("Clear Form");

    public IncidentFormPanel() {
        setLayout(new BorderLayout(5, 5));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        severitySlider.setMajorTickSpacing(1);
        severitySlider.setPaintTicks(true);
        severitySlider.setPaintLabels(true);
        severitySlider.setSnapToTicks(true);
        severitySlider.setPreferredSize(new Dimension(150, 42));   // keeps the form narrow

        JPanel sliderCell = new JPanel(new BorderLayout(4, 0));
        sliderCell.add(severitySlider, BorderLayout.CENTER);
        sliderCell.add(severityValueLabel, BorderLayout.EAST);

        JPanel grid = new JPanel(new GridLayout(0, 2, 6, 6));
        grid.add(new JLabel("Incident ID"));          grid.add(idField);
        grid.add(new JLabel("Description"));          grid.add(descriptionField);
        grid.add(new JLabel("Distance from base (km)")); grid.add(distanceField);
        grid.add(new JLabel("Incident type"));        grid.add(typeCombo);
        grid.add(new JLabel("Severity (1-5)"));       grid.add(sliderCell);
        grid.add(captionA);                           grid.add(fieldA);
        grid.add(captionB);                           grid.add(fieldB);
        grid.add(new JLabel("Option"));               grid.add(flagCheckBox);

        JPanel north = new JPanel(new BorderLayout());
        north.add(grid, BorderLayout.NORTH);
        add(north, BorderLayout.NORTH);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 4));
        buttons.add(reportButton);
        buttons.add(clearButton);
        add(buttons, BorderLayout.SOUTH);

        applyType((IncidentType) typeCombo.getSelectedItem());
    }

    /**
     * Shows the captions of the chosen incident type and disables the inputs it does not use.
     * Fields A and B are always emptied, so a value typed for the previous type (a patient
     * count, for example) can never be submitted as a property of the newly chosen type.
     */
    public void applyType(IncidentType type) {
        fieldA.setText("");
        fieldB.setText("");
        setUsage(captionA, fieldA, type.getCaptionA());
        setUsage(captionB, fieldB, type.getCaptionB());
        boolean hasFlag = type.getCheckCaption() != null;
        flagCheckBox.setText(hasFlag ? type.getCheckCaption() : "(not used)");
        flagCheckBox.setEnabled(hasFlag);
        if (!hasFlag) flagCheckBox.setSelected(false);
    }

    private static void setUsage(JLabel label, JTextField input, String caption) {
        boolean used = caption != null;
        label.setText(used ? caption : "(not used)");
        label.setEnabled(used);
        input.setEnabled(used);
        if (!used) input.setText("");
    }

    /** Updates the number shown beside the slider. */
    public void showSeverity(int value) { severityValueLabel.setText(String.valueOf(value)); }

    public void clearForm() {
        idField.setText("");
        descriptionField.setText("");
        distanceField.setText("");
        fieldA.setText("");
        fieldB.setText("");
        flagCheckBox.setSelected(false);
        severitySlider.setValue(3);
        idField.requestFocusInWindow();
    }

    public JTextField getIdField() { return idField; }
    public JTextField getDescriptionField() { return descriptionField; }
    public JTextField getDistanceField() { return distanceField; }
    public JComboBox<IncidentType> getTypeCombo() { return typeCombo; }
    public IncidentType getSelectedType() { return (IncidentType) typeCombo.getSelectedItem(); }
    public JSlider getSeveritySlider() { return severitySlider; }
    public JTextField getFieldA() { return fieldA; }
    public JTextField getFieldB() { return fieldB; }
    public JCheckBox getFlagCheckBox() { return flagCheckBox; }
    public JButton getReportButton() { return reportButton; }
    public JButton getClearButton() { return clearButton; }
}
