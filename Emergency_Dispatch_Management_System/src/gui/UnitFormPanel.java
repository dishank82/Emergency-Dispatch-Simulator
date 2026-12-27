package gui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.EnumMap;

/**
 * VIEW: the "Add Response Unit" form. It only holds Swing components and knows how to show
 * and hide the type-specific fields; it never touches the model. The controller reads the
 * values through the getters and attaches the listeners.
 */
public class UnitFormPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final JTextField idField = new JTextField(7);
    private final JTextField nameField = new JTextField(7);
    private final JTextField speedField = new JTextField(7);
    private final JComboBox<UnitType> typeCombo = new JComboBox<UnitType>(UnitType.values());

    private final EnumMap<UnitField, JLabel> fieldLabels = new EnumMap<UnitField, JLabel>(UnitField.class);
    private final EnumMap<UnitField, JTextField> fieldInputs = new EnumMap<UnitField, JTextField>(UnitField.class);

    private final JLabel hintLabel = new JLabel(" ");
    private final JButton addButton = new JButton("Add Response Unit");
    private final JButton clearButton = new JButton("Clear Form");

    public UnitFormPanel() {
        setLayout(new BorderLayout(5, 5));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel grid = new JPanel(new GridLayout(0, 2, 6, 6));
        addRow(grid, "Unit ID", idField);
        addRow(grid, "Name", nameField);
        addRow(grid, "Max speed (km/h)", speedField);
        addRow(grid, "Unit type", typeCombo);

        for (UnitField field : UnitField.values()) {
            JLabel label = new JLabel(field.getLabel());
            JTextField input = new JTextField(7);
            fieldLabels.put(field, label);
            fieldInputs.put(field, input);
            addRow(grid, label, input);
        }

        JPanel north = new JPanel(new BorderLayout(4, 6));
        north.add(grid, BorderLayout.NORTH);
        north.add(hintLabel, BorderLayout.CENTER);
        add(north, BorderLayout.NORTH);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 4));
        buttons.add(addButton);
        buttons.add(clearButton);
        add(buttons, BorderLayout.SOUTH);

        applyType((UnitType) typeCombo.getSelectedItem());
    }

    private static void addRow(JPanel grid, String caption, java.awt.Component input) {
        addRow(grid, new JLabel(caption), input);
    }

    private static void addRow(JPanel grid, JLabel label, java.awt.Component input) {
        grid.add(label);
        grid.add(input);
    }

    /** Enables only the inputs the chosen unit type needs and fills in sensible defaults. */
    public void applyType(UnitType type) {
        for (UnitField field : UnitField.values()) {
            boolean used = type.uses(field);
            JTextField input = fieldInputs.get(field);
            JLabel label = fieldLabels.get(field);
            input.setEnabled(used);
            label.setEnabled(used);
            input.setText(used ? type.defaultValue(field) : "");
            label.setText(field == UnitField.SUPPLIES ? type.getSuppliesLabel() : field.getLabel());
        }
        hintLabel.setText("<html><i>" + type.getHint() + "</i></html>");
    }

    /** Empties the common fields and restores the defaults of the selected type. */
    public void clearForm() {
        idField.setText("");
        nameField.setText("");
        speedField.setText("");
        applyType((UnitType) typeCombo.getSelectedItem());
        idField.requestFocusInWindow();
    }

    public JTextField getIdField() { return idField; }
    public JTextField getNameField() { return nameField; }
    public JTextField getSpeedField() { return speedField; }
    public JComboBox<UnitType> getTypeCombo() { return typeCombo; }
    public JTextField getFieldInput(UnitField field) { return fieldInputs.get(field); }
    public UnitType getSelectedType() { return (UnitType) typeCombo.getSelectedItem(); }
    public JButton getAddButton() { return addButton; }
    public JButton getClearButton() { return clearButton; }
}
