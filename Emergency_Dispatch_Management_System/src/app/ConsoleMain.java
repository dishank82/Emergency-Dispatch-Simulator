package app;

import dispatch.DispatchManager;
import dispatch.DispatchPolicy;
import exceptions.InvalidOperationException;
import incidents.FireIncident;
import incidents.Incident;
import incidents.InfrastructureIncident;
import incidents.MedicalIncident;
import incidents.SearchIncident;
import incidents.SecurityIncident;
import units.Ambulance;
import units.FireEngine;
import units.RepairVan;
import units.ResponseUnit;
import units.SearchDrone;
import units.SecurityResponseUnit;

import java.util.Scanner;

/**
 * Menu-driven command-line interface kept from Assignment 2 (the GUI entry point is app.Main).
 *
 * Every operation is wrapped in a try/catch so that a recoverable error reports a
 * useful message and returns to the menu instead of terminating the application.
 */
public class ConsoleMain {

    private static final Scanner SC = new Scanner(System.in);
    private static final DispatchManager MANAGER = new DispatchManager();

    public static void main(String[] args) {
        System.out.println("Emergency Response Dispatch and Incident Management System");

        boolean running = true;
        while (running) {
            printMenu();
            int choice = readInt("Enter your choice: ");
            try {
                switch (choice) {
                    case 1:  addUnit(); break;
                    case 2:  MANAGER.removeUnit(readNonEmpty("Unit ID to remove: "));
                             System.out.println("Response unit removed."); break;
                    case 3:  findUnit(); break;
                    case 4:  addIncident(); break;
                    case 5:  MANAGER.removeIncident(readNonEmpty("Incident ID to remove: "));
                             System.out.println("Incident removed."); break;
                    case 6:  findIncident(); break;
                    case 7:  MANAGER.listUnits(); break;
                    case 8:  MANAGER.displayAvailableUnits(); break;
                    case 9:  MANAGER.listIncidents(); break;
                    case 10: MANAGER.displayIncidentsByStatus(readNonEmpty("Status (OPEN / ASSIGNED / RESOLVED): ")); break;
                    case 11: MANAGER.displayDispatchCandidates(readNonEmpty("Incident ID: ")); break;
                    case 12: dispatch(); break;
                    case 13: MANAGER.resolveIncident(readNonEmpty("Incident ID: ")); break;
                    case 14: MANAGER.displayUnitsSortedByDistance(); break;
                    case 15: MANAGER.displayIncidentsSortedByPriority(); break;
                    case 16: MANAGER.displayDistinctCapabilities(); break;
                    case 17: System.out.println(MANAGER.generateReport()); break;
                    case 18: MANAGER.saveState(readNonEmpty("File prefix: ")); break;
                    case 19: MANAGER.loadState(readNonEmpty("File prefix: ")); break;
                    case 20: running = false; break;
                    // ---- Assignment 1 options that are kept (renumbered after the required 1-20) ----
                    case 21: MANAGER.refuelAll(readPositiveDouble("Refuel amount (litres): ")); break;
                    case 22: MANAGER.rechargeAll(readPositiveDouble("Recharge amount (units): ")); break;
                    case 23: MANAGER.refillAllWater(readPositiveDouble("Water refill amount (litres): ")); break;
                    case 24: MANAGER.restockAllSupplies(readPositiveInt("Supply/equipment amount: ")); break;
                    case 25: MANAGER.displayUnserviceableIncidents(); break;
                    case 26: configurePolicy(); break;
                    default: System.out.println("Invalid menu choice. Please enter a number from 1 to 26.");
                }
            } catch (RuntimeException e) {
                System.out.println("ERROR: " + e.getMessage());
            }
        }

        SC.close();
        System.out.println("Application terminated.");
    }

    private static void printMenu() {
        System.out.println("\n================ EMERGENCY DISPATCH SYSTEM ================");
        System.out.println(" 1. Add Response Unit");
        System.out.println(" 2. Remove Response Unit");
        System.out.println(" 3. Find Response Unit");
        System.out.println();
        System.out.println(" 4. Report Incident");
        System.out.println(" 5. Remove Incident");
        System.out.println(" 6. Find Incident");
        System.out.println();
        System.out.println(" 7. List All Response Units");
        System.out.println(" 8. List Available Response Units");
        System.out.println();
        System.out.println(" 9. List All Incidents");
        System.out.println("10. List Incidents by Status");
        System.out.println();
        System.out.println("11. Preview Dispatch Candidates");
        System.out.println("12. Dispatch Incident");
        System.out.println("13. Resolve Incident");
        System.out.println();
        System.out.println("14. Display Units Sorted by Distance");
        System.out.println("15. Display Incidents Sorted by Priority");
        System.out.println();
        System.out.println("16. Display Distinct Capabilities");
        System.out.println("17. Generate System Report");
        System.out.println();
        System.out.println("18. Save State");
        System.out.println("19. Load State");
        System.out.println();
        System.out.println("20. Exit");
        System.out.println("---- Assignment 1 extensions ----");
        System.out.println("21. Refuel Fuel-Powered Units");
        System.out.println("22. Recharge Battery-Powered Units");
        System.out.println("23. Refill Water Carriers");
        System.out.println("24. Restock Supply Carriers");
        System.out.println("25. Display Unserviceable Incidents");
        System.out.println("26. Configure Dispatch Policy");
        System.out.println("===========================================================");
    }

    /* ---------------- unit creation ---------------- */

    private static void addUnit() {
        System.out.println("\nUnit types:");
        System.out.println("  1 Ambulance             (MEDICAL,  fuel + patients)");
        System.out.println("  2 Fire Engine           (FIRE,     fuel + water)");
        System.out.println("  3 Repair Van            (REPAIR,   fuel + supplies)");
        System.out.println("  4 Search Drone          (SEARCH,   battery)");
        System.out.println("  5 Security Response Unit(SECURITY, fuel + equipment)");
        System.out.println("  6 Generic Ground Unit   (GENERAL,  no consumable resource)");

        int type = readInt("Type: ");
        String id = readNonEmpty("ID: ");
        String name = readNonEmpty("Name: ");
        double speed = readPositiveDouble("Maximum speed (km/h): ");

        ResponseUnit unit;
        switch (type) {
            case 1:
                unit = new Ambulance(id, name, speed,
                        readTrafficFactor(),
                        readRangeDouble("Fuel level (0-" + Ambulance.FUEL_CAPACITY + "): ", 0, Ambulance.FUEL_CAPACITY),
                        readRangeInt("Current patients (0-" + Ambulance.PATIENT_CAPACITY + "): ", 0, Ambulance.PATIENT_CAPACITY));
                break;
            case 2:
                unit = new FireEngine(id, name, speed,
                        readTrafficFactor(),
                        readRangeDouble("Fuel level (0-" + FireEngine.FUEL_CAPACITY + "): ", 0, FireEngine.FUEL_CAPACITY),
                        readRangeDouble("Water level (0-" + FireEngine.WATER_CAPACITY + "): ", 0, FireEngine.WATER_CAPACITY));
                break;
            case 3:
                unit = new RepairVan(id, name, speed,
                        readTrafficFactor(),
                        readRangeDouble("Fuel level (0-" + RepairVan.FUEL_CAPACITY + "): ", 0, RepairVan.FUEL_CAPACITY),
                        readRangeInt("Supply level (0-" + RepairVan.SUPPLY_CAPACITY + "): ", 0, RepairVan.SUPPLY_CAPACITY));
                break;
            case 4:
                unit = new SearchDrone(id, name, speed,
                        readRangeDouble("Battery level (0-" + SearchDrone.BATTERY_CAPACITY + "): ", 0, SearchDrone.BATTERY_CAPACITY));
                break;
            case 5:
                unit = new SecurityResponseUnit(id, name, speed,
                        readTrafficFactor(),
                        readRangeDouble("Fuel level (0-" + SecurityResponseUnit.FUEL_CAPACITY + "): ", 0, SecurityResponseUnit.FUEL_CAPACITY),
                        readRangeInt("Security equipment (0-" + SecurityResponseUnit.SUPPLY_CAPACITY + "): ", 0, SecurityResponseUnit.SUPPLY_CAPACITY));
                break;
            case 6:
                unit = new units.GroundResponseUnit(id, name, speed, readTrafficFactor());
                break;
            default:
                throw new InvalidOperationException("Unsupported response-unit type: " + type);
        }

        MANAGER.addUnit(unit);
        System.out.println("Response unit " + unit.getId() + " added (" + unit.getCapability() + ").");
    }

    /* ---------------- incident creation ---------------- */

    private static void addIncident() {
        System.out.println("\nIncident types: 1 Medical, 2 Fire, 3 Infrastructure, 4 Search, 5 Security, 6 General");
        int type = readInt("Type: ");
        String id = readNonEmpty("ID: ");
        String description = readNonEmpty("Description: ");
        double distance = readNonNegativeDouble("Distance from base (km): ");
        int severity = readRangeInt("Severity (1-5): ", 1, 5);

        Incident incident;
        switch (type) {
            case 1: {
                int patients = readNonNegativeInt("Patient count: ");
                int critical = readRangeInt("Critical patients (0-" + patients + "): ", 0, patients);
                incident = new MedicalIncident(id, description, distance, severity, patients, critical);
                break;
            }
            case 2:
                incident = new FireIncident(id, description, distance, severity,
                        readNonNegativeDouble("Affected area (sq.m): "),
                        readBoolean("Hazardous material (true/false): "));
                break;
            case 3:
                incident = new InfrastructureIncident(id, description, distance, severity,
                        readNonNegativeInt("Affected users: "),
                        readBoolean("Critical service (true/false): "));
                break;
            case 4:
                incident = new SearchIncident(id, description, distance, severity,
                        readNonNegativeInt("Missing persons: "),
                        readNonNegativeDouble("Search area (sq.km): "));
                break;
            case 5:
                incident = new SecurityIncident(id, description, distance, severity,
                        readRangeInt("Threat level (1-5): ", 1, 5),
                        readNonNegativeInt("People at risk: "));
                break;
            case 6:
                incident = new Incident(id, description, distance, severity);
                break;
            default:
                throw new InvalidOperationException("Unsupported incident type: " + type);
        }

        MANAGER.addIncident(incident);
        System.out.println("Incident " + incident.getId() + " reported (requires "
            + incident.getRequiredCapability() + ", priority weight "
            + incident.getPriorityWeight() + ").");
    }

    /* ---------------- other actions ---------------- */

    private static void findUnit() {
        ResponseUnit u = MANAGER.findUnit(readNonEmpty("Unit ID: "));
        System.out.println(u == null ? "Response unit not found." : "\n" + u.displayInfo());
    }

    private static void findIncident() {
        Incident i = MANAGER.findIncident(readNonEmpty("Incident ID: "));
        System.out.println(i == null ? "Incident not found." : "\n" + i.displayInfo());
    }

    private static void dispatch() {
        ResponseUnit unit = MANAGER.dispatchBestUnit(readNonEmpty("Incident ID: "));
        System.out.println("Selected unit: " + unit.getId() + " (" + unit.getName() + ")");
    }

    private static void configurePolicy() {
        DispatchPolicy p = MANAGER.getPolicy();
        System.out.println("\nCurrent policy:");
        System.out.println("1 low fuel threshold    = " + p.getLowFuelThreshold());
        System.out.println("2 low fuel penalty      = " + p.getLowFuelPenalty());
        System.out.println("3 low battery threshold = " + p.getLowBatteryThreshold());
        System.out.println("4 low battery penalty   = " + p.getLowBatteryPenalty());
        System.out.println("5 low water threshold   = " + p.getLowWaterThreshold());
        System.out.println("6 low water penalty     = " + p.getLowWaterPenalty());
        System.out.println("7 low supply threshold  = " + p.getLowSupplyThreshold());
        System.out.println("8 low supply penalty    = " + p.getLowSupplyPenalty());

        int field = readRangeInt("Value to change (1-8, 0 to cancel): ", 0, 8);
        if (field == 0) return;
        double value = readNonNegativeDouble("New value: ");

        switch (field) {
            case 1: p.setLowFuelThreshold(value); break;
            case 2: p.setLowFuelPenalty(value); break;
            case 3: p.setLowBatteryThreshold(value); break;
            case 4: p.setLowBatteryPenalty(value); break;
            case 5: p.setLowWaterThreshold(value); break;
            case 6: p.setLowWaterPenalty(value); break;
            case 7: p.setLowSupplyThreshold(value); break;
            case 8: p.setLowSupplyPenalty(value); break;
        }
        System.out.println("Dispatch policy updated.");
    }

    /* ---------------- validated input helpers ---------------- */

    private static String readNonEmpty(String prompt) {
        while (true) {
            System.out.print(prompt);
            if (!SC.hasNextLine()) return "";
            String s = SC.nextLine().trim();
            if (!s.isEmpty()) return s;
            System.out.println("Input cannot be empty.");
        }
    }

    private static int readInt(String prompt) {
        while (true) {
            try {
                return Integer.parseInt(readNonEmpty(prompt));
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid whole number.");
            }
        }
    }

    private static int readPositiveInt(String prompt) {
        while (true) {
            int x = readInt(prompt);
            if (x > 0) return x;
            System.out.println("Value must be greater than zero.");
        }
    }

    private static int readNonNegativeInt(String prompt) {
        while (true) {
            int x = readInt(prompt);
            if (x >= 0) return x;
            System.out.println("Value cannot be negative.");
        }
    }

    private static int readRangeInt(String prompt, int min, int max) {
        while (true) {
            int x = readInt(prompt);
            if (x >= min && x <= max) return x;
            System.out.println("Value must be between " + min + " and " + max + ".");
        }
    }

    private static double readDouble(String prompt) {
        while (true) {
            try {
                double x = Double.parseDouble(readNonEmpty(prompt));
                if (Double.isFinite(x)) return x;
            } catch (NumberFormatException ignored) { }
            System.out.println("Please enter a valid number.");
        }
    }

    private static double readPositiveDouble(String prompt) {
        while (true) {
            double x = readDouble(prompt);
            if (x > 0) return x;
            System.out.println("Value must be greater than zero.");
        }
    }

    private static double readNonNegativeDouble(String prompt) {
        while (true) {
            double x = readDouble(prompt);
            if (x >= 0) return x;
            System.out.println("Value cannot be negative.");
        }
    }

    private static double readRangeDouble(String prompt, double min, double max) {
        while (true) {
            double x = readDouble(prompt);
            if (x >= min && x <= max) return x;
            System.out.println("Value must be between " + min + " and " + max + ".");
        }
    }

    private static double readTrafficFactor() {
        while (true) {
            double x = readDouble("Traffic factor (>= 1.0): ");
            if (x >= 1.0) return x;
            System.out.println("Traffic factor must be at least 1.0.");
        }
    }

    private static boolean readBoolean(String prompt) {
        while (true) {
            String s = readNonEmpty(prompt);
            if ("true".equalsIgnoreCase(s) || "yes".equalsIgnoreCase(s) || "y".equalsIgnoreCase(s)) return true;
            if ("false".equalsIgnoreCase(s) || "no".equalsIgnoreCase(s) || "n".equalsIgnoreCase(s)) return false;
            System.out.println("Please enter true or false.");
        }
    }
}
