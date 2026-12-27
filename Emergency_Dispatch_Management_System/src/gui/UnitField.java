package gui;

/**
 * The optional input fields of the "Add Response Unit" form. Which of them a particular
 * unit type needs is declared in {@link UnitType}.
 */
public enum UnitField {
    TRAFFIC("Traffic factor"),
    FUEL("Fuel level"),
    WATER("Water level"),
    BATTERY("Battery level"),
    SUPPLIES("Supply level"),
    PATIENTS("Current patients");

    private final String label;

    UnitField(String label) { this.label = label; }

    public String getLabel() { return label; }
}
