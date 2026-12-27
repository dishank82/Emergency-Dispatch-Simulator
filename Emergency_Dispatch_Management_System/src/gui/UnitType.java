package gui;

import units.Ambulance;
import units.FireEngine;
import units.RepairVan;
import units.SearchDrone;
import units.SecurityResponseUnit;

import java.util.EnumSet;

/**
 * Response-unit types offered by the combo box. Each constant lists the extra fields the form
 * must collect for it, so the form can enable exactly those fields when the selection changes.
 * Capacities come straight from the model classes, so the hints never go out of date.
 */
public enum UnitType {

    AMBULANCE("Ambulance", "Supplies",
            "Fuel 0-" + Ambulance.FUEL_CAPACITY + ", patients 0-" + Ambulance.PATIENT_CAPACITY,
            UnitField.TRAFFIC, UnitField.FUEL, UnitField.PATIENTS),

    FIRE_ENGINE("Fire Engine", "Supplies",
            "Fuel 0-" + FireEngine.FUEL_CAPACITY + ", water 0-" + FireEngine.WATER_CAPACITY,
            UnitField.TRAFFIC, UnitField.FUEL, UnitField.WATER),

    REPAIR_VAN("Repair Van", "Supply level",
            "Fuel 0-" + RepairVan.FUEL_CAPACITY + ", supplies 0-" + RepairVan.SUPPLY_CAPACITY,
            UnitField.TRAFFIC, UnitField.FUEL, UnitField.SUPPLIES),

    SEARCH_DRONE("Search Drone", "Supplies",
            "Battery 0-" + SearchDrone.BATTERY_CAPACITY,
            UnitField.BATTERY),

    SECURITY_UNIT("Security Response Unit", "Equipment kits",
            "Fuel 0-" + SecurityResponseUnit.FUEL_CAPACITY + ", equipment 0-" + SecurityResponseUnit.SUPPLY_CAPACITY,
            UnitField.TRAFFIC, UnitField.FUEL, UnitField.SUPPLIES),

    GROUND_UNIT("Generic Ground Unit", "Supplies",
            "Traffic factor must be at least 1.0",
            UnitField.TRAFFIC);

    private final String label;
    private final String suppliesLabel;
    private final String hint;
    private final EnumSet<UnitField> fields;

    UnitType(String label, String suppliesLabel, String hint, UnitField first, UnitField... rest) {
        this.label = label;
        this.suppliesLabel = suppliesLabel;
        this.hint = hint;
        this.fields = EnumSet.of(first, rest);
    }

    /** True when this unit type needs the given extra field. */
    public boolean uses(UnitField field) { return fields.contains(field); }

    /** Text shown beside the SUPPLIES input (repair vans use supplies, security units use equipment). */
    public String getSuppliesLabel() { return suppliesLabel; }

    /** One-line description of the legal ranges for this type. */
    public String getHint() { return hint; }

    /** Initial value placed in a field when this type is selected (full tanks, no patients). */
    public String defaultValue(UnitField field) {
        switch (field) {
            case TRAFFIC:  return "1.0";
            case PATIENTS: return "0";
            case BATTERY:  return String.valueOf(SearchDrone.BATTERY_CAPACITY);
            case WATER:    return String.valueOf(FireEngine.WATER_CAPACITY);
            case SUPPLIES: return this == SECURITY_UNIT
                    ? String.valueOf(SecurityResponseUnit.SUPPLY_CAPACITY)
                    : String.valueOf(RepairVan.SUPPLY_CAPACITY);
            case FUEL:
                switch (this) {
                    case AMBULANCE:     return String.valueOf(Ambulance.FUEL_CAPACITY);
                    case FIRE_ENGINE:   return String.valueOf(FireEngine.FUEL_CAPACITY);
                    case REPAIR_VAN:    return String.valueOf(RepairVan.FUEL_CAPACITY);
                    default:            return String.valueOf(SecurityResponseUnit.FUEL_CAPACITY);
                }
            default: return "";
        }
    }

    @Override
    public String toString() { return label; }
}
