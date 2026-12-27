package controller;

import dispatch.DispatchManager;
import gui.UnitField;
import gui.UnitFormPanel;
import gui.UnitType;
import units.Ambulance;
import units.FireEngine;
import units.GroundResponseUnit;
import units.RepairVan;
import units.ResponseUnit;
import units.SearchDrone;
import units.SecurityResponseUnit;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/**
 * CONTROLLER for the "Add Response Unit" form.
 *
 *   AddUnitListener      Add button  -> read + validate fields, build the unit, model.addUnit()
 *   UnitTypeListener     combo box   -> show only the fields the selected type needs
 *   ClearFormListener    Clear button
 */
public class UnitFormController {

    private final DispatchManager model;
    private final UnitFormPanel form;
    private final Feedback feedback;

    public UnitFormController(DispatchManager model, UnitFormPanel form, Feedback feedback) {
        this.model = model;
        this.form = form;
        this.feedback = feedback;
    }

    public void attach() {
        form.getAddButton().addActionListener(new AddUnitListener());
        form.getClearButton().addActionListener(new ClearFormListener());
        form.getTypeCombo().addActionListener(new UnitTypeListener());
    }

    private class AddUnitListener extends SafeAction {
        AddUnitListener() { super(feedback); }

        @Override
        void perform() {
            ResponseUnit unit = buildUnit();
            model.addUnit(unit);                       // the model rejects duplicate IDs
            feedback.stateChanged();
            form.clearForm();
            feedback.result("Response unit added", unit.displayInfo() + "\n",
                    "Added " + unit.getId() + " (" + unit.getCapability() + ").");
        }
    }

    /**
     * Reads the form and constructs the unit. Choosing the class to construct from the
     * selected combo-box entry is object creation, not dispatch logic; every behavioural
     * decision stays in the unit classes.
     */
    private ResponseUnit buildUnit() {
        String id = InputParser.text(form.getIdField(), "Unit ID");
        String name = InputParser.text(form.getNameField(), "Name");
        double speed = InputParser.decimal(form.getSpeedField(), "Maximum speed");
        UnitType type = form.getSelectedType();

        switch (type) {
            case AMBULANCE:
                return new Ambulance(id, name, speed, traffic(), fuel(), patients());
            case FIRE_ENGINE:
                return new FireEngine(id, name, speed, traffic(), fuel(), water());
            case REPAIR_VAN:
                return new RepairVan(id, name, speed, traffic(), fuel(), supplies(type));
            case SEARCH_DRONE:
                return new SearchDrone(id, name, speed, battery());
            case SECURITY_UNIT:
                return new SecurityResponseUnit(id, name, speed, traffic(), fuel(), supplies(type));
            default:
                return new GroundResponseUnit(id, name, speed, traffic());
        }
    }

    private double traffic()  { return InputParser.decimal(form.getFieldInput(UnitField.TRAFFIC), "Traffic factor"); }
    private double fuel()     { return InputParser.decimal(form.getFieldInput(UnitField.FUEL), "Fuel level"); }
    private double water()    { return InputParser.decimal(form.getFieldInput(UnitField.WATER), "Water level"); }
    private double battery()  { return InputParser.decimal(form.getFieldInput(UnitField.BATTERY), "Battery level"); }
    private int patients()    { return InputParser.integer(form.getFieldInput(UnitField.PATIENTS), "Current patients"); }
    private int supplies(UnitType type) {
        return InputParser.integer(form.getFieldInput(UnitField.SUPPLIES), type.getSuppliesLabel());
    }

    private class UnitTypeListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            UnitType type = form.getSelectedType();
            form.applyType(type);
        }
    }

    private class ClearFormListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) { form.clearForm(); }
    }
}
