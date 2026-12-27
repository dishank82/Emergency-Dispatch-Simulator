package app;

import dispatch.DispatchManager;

import exceptions.DuplicateIdException;
import exceptions.InvalidOperationException;
import exceptions.NoSuitableUnitException;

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

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;

/**
 * Test scenarios for Assignment 2 (collections).
 *
 *   Part A - the ten tests required by section 15 of the Assignment 2 handout (Test 1 .. Test 10).
 *   Part B - the Assignment 1 scenarios that are still meaningful after the migration to
 *            collections (labelled A1-n). The two array-only scenarios (full array and
 *            array shifting) were replaced by Test 3 and by the map-removal checks.
 *
 * Every test prints what it is doing and then prints PASS or FAIL for each thing that was
 * checked. A summary is printed at the end.
 */
public class TestScenarios {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("################ PART A - ASSIGNMENT 2 REQUIRED TESTS ################");
        test1HashMapLookup();
        test2DuplicateId();
        test3DynamicStorage();
        test4ArrayListQuery();
        test5HashSet();
        test6UnitSorting();
        test7IncidentSorting();
        test8Dispatch();
        test9SaveAndLoad();
        test9bLoadingErrors();
        test10Extension();

        System.out.println();
        System.out.println("################ PART B - ASSIGNMENT 1 REGRESSION (on collections) ################");
        test1();
        test4();
        test5();
        test6();
        test7();
        test8();
        test9();
        test10();
        test11();
        test12();
        test13();
        test15();

        System.out.println();
        System.out.println("=========================================================");
        System.out.println("TOTAL PASSED: " + passed + "    TOTAL FAILED: " + failed);
        System.out.println("=========================================================");
    }

    // ---------------------------------------------------------------
    // Small helper methods used by every test
    // ---------------------------------------------------------------

    private static void title(String label, String text) {
        System.out.println();
        System.out.println("=========================================================");
        System.out.println("TEST " + label + " - " + text);
        System.out.println("=========================================================");
    }

    /** Used by the carried-over Assignment 1 scenarios. */
    private static void title(int number, String text) {
        title("A1-" + number, text);
    }

    private static void check(String what, boolean condition) {
        if (condition) {
            passed = passed + 1;
            System.out.println("   PASS : " + what);
        } else {
            failed = failed + 1;
            System.out.println("   FAIL : " + what);
        }
    }

    private static String idsOfUnits(ArrayList<ResponseUnit> list) {
        StringBuilder sb = new StringBuilder();
        for (ResponseUnit u : list) sb.append(u.getId()).append(' ');
        return sb.toString().trim();
    }

    private static String idsOfIncidents(ArrayList<Incident> list) {
        StringBuilder sb = new StringBuilder();
        for (Incident i : list) sb.append(i.getId()).append(' ');
        return sb.toString().trim();
    }

    // Test 9 saves and loads through this prefix and removes the two files again, so the
    // sample_units.csv / sample_incidents.csv files shipped with the submission stay intact.
    private static final String TEMP_PREFIX = "test_tmp";

    private static void deleteQuietly(String prefix) {
        new File(prefix + "_units.csv").delete();
        new File(prefix + "_incidents.csv").delete();
    }

    // ===============================================================
    //                    PART A - REQUIRED TESTS
    // ===============================================================

    // ---------------------------------------------------------------
    // TEST 1 - HashMap lookup by ID
    // ---------------------------------------------------------------
    private static void test1HashMapLookup() {
        title("1", "HashMap Lookup");

        DispatchManager m = new DispatchManager();
        Ambulance a = new Ambulance("U101", "Central Ambulance", 100, 1.10, 80, 0);
        FireEngine f = new FireEngine("U102", "Central Fire Engine", 80, 1.20, 150, 3000);
        SearchDrone d = new SearchDrone("U103", "Search Drone 1", 100, 100);
        RepairVan r = new RepairVan("U104", "Repair Van 1", 90, 1.10, 100, 30);
        m.addUnit(a);
        m.addUnit(f);
        m.addUnit(d);
        m.addUnit(r);

        MedicalIncident mi = new MedicalIncident("I201", "Road accident", 12, 4, 2, 1);
        FireIncident fi = new FireIncident("I202", "Warehouse fire", 18, 5, 500, true);
        m.addIncident(mi);
        m.addIncident(fi);

        ResponseUnit found = m.findUnit("U103");
        System.out.println("findUnit(\"U103\") -> " + found.getId() + " (" + found.getClass().getSimpleName() + ")");
        System.out.println("findUnit(\"U999\") -> " + m.findUnit("U999"));

        check("U103 is retrieved directly by its ID", found == d);
        check("the object retrieved is the same object that was stored (a SearchDrone)", found instanceof SearchDrone);
        check("U101 / U102 / U104 are retrieved as the objects that were stored",
                m.findUnit("U101") == a && m.findUnit("U102") == f && m.findUnit("U104") == r);
        check("an unknown unit ID returns null", m.findUnit("U999") == null);
        check("a null unit ID returns null", m.findUnit(null) == null);
        check("incidents are found by ID too",
                m.findIncident("I201") == mi && m.findIncident("I202") == fi);
        check("an unknown incident ID returns null", m.findIncident("I999") == null);
        check("4 units and 2 incidents are stored", m.getUnitCount() == 4 && m.getIncidentCount() == 2);
    }

    // ---------------------------------------------------------------
    // TEST 2 - Duplicate ID (and null object)
    // ---------------------------------------------------------------
    private static void test2DuplicateId() {
        title("2", "Duplicate ID");

        DispatchManager m = new DispatchManager();
        Ambulance original = new Ambulance("U01", "Ambulance A", 100, 1.0, 80, 0);
        m.addUnit(original);

        boolean unitRejected = false;
        try {
            m.addUnit(new FireEngine("U01", "Fire Engine B", 80, 1.0, 150, 3000));
        } catch (DuplicateIdException e) {
            unitRejected = true;
            System.out.println("   caught: " + e.getMessage());
        }

        MedicalIncident firstIncident = new MedicalIncident("I01", "Road accident", 10, 3, 2, 1);
        m.addIncident(firstIncident);

        boolean incidentRejected = false;
        try {
            m.addIncident(new FireIncident("I01", "Warehouse fire", 20, 4, 500, false));
        } catch (DuplicateIdException e) {
            incidentRejected = true;
            System.out.println("   caught: " + e.getMessage());
        }

        boolean nullUnitRejected = false;
        try {
            m.addUnit(null);
        } catch (InvalidOperationException e) {
            nullUnitRejected = true;
            System.out.println("   caught: " + e.getMessage());
        }

        boolean nullIncidentRejected = false;
        try {
            m.addIncident(null);
        } catch (InvalidOperationException e) {
            nullIncidentRejected = true;
            System.out.println("   caught: " + e.getMessage());
        }

        check("a duplicate unit ID is rejected", unitRejected);
        check("a duplicate incident ID is rejected", incidentRejected);
        check("a null unit is rejected", nullUnitRejected);
        check("a null incident is rejected", nullIncidentRejected);
        check("the original objects were not overwritten",
                m.findUnit("U01") == original && m.findIncident("I01") == firstIncident);
        check("nothing was stored twice", m.getUnitCount() == 1 && m.getIncidentCount() == 1);
    }

    // ---------------------------------------------------------------
    // TEST 3 - Dynamic storage: no fixed capacity any more
    // ---------------------------------------------------------------
    private static void test3DynamicStorage() {
        title("3", "Dynamic Storage");

        DispatchManager m = new DispatchManager();
        int unitTotal = 500;       // Assignment 1 allowed only 50 units
        int incidentTotal = 300;   // Assignment 1 allowed only 100 incidents

        for (int i = 0; i < unitTotal; i++) {
            m.addUnit(new Ambulance(String.format("U%04d", i), "Ambulance " + i, 100, 1.0, 80, 0));
        }
        for (int i = 0; i < incidentTotal; i++) {
            m.addIncident(new MedicalIncident(String.format("I%04d", i), "Incident " + i, 10, 3, 1, 0));
        }

        System.out.println("Stored " + m.getUnitCount() + " units and " + m.getIncidentCount() + " incidents.");

        check("all 500 units were accepted (old limit was 50)", m.getUnitCount() == unitTotal);
        check("all 300 incidents were accepted (old limit was 100)", m.getIncidentCount() == incidentTotal);
        check("the very first and the very last unit can both be found",
                m.findUnit("U0000") != null && m.findUnit("U0499") != null);
        check("the last incident can be found", m.findIncident("I0299") != null);

        for (int i = 0; i < 100; i++) {
            m.removeUnit(String.format("U%04d", i));
        }
        check("removing 100 units leaves 400 (no shifting, no holes)", m.getUnitCount() == 400);
        check("a removed unit is gone and a later one is untouched",
                m.findUnit("U0050") == null && m.findUnit("U0100") != null);

        m.addUnit(new Ambulance("U0050", "Re-used ID", 100, 1.0, 80, 0));
        check("a removed ID can be used again", m.findUnit("U0050") != null && m.getUnitCount() == 401);
    }

    // ---------------------------------------------------------------
    // TEST 4 - ArrayList query results
    // ---------------------------------------------------------------
    private static void test4ArrayListQuery() {
        title("4", "ArrayList Query");

        DispatchManager m = new DispatchManager();
        m.addUnit(new Ambulance("U01", "Ambulance 1", 100, 1.0, 80, 0));
        m.addUnit(new Ambulance("U02", "Ambulance 2", 100, 1.0, 80, 0));
        m.addUnit(new FireEngine("F01", "Engine 1", 80, 1.0, 150, 3000));
        m.addUnit(new SearchDrone("D01", "Drone 1", 100, 100));
        m.addUnit(new RepairVan("R01", "Van 1", 90, 1.0, 100, 30));
        m.addUnit(new RepairVan("R02", "Van 2", 90, 1.0, 100, 30));

        m.addIncident(new MedicalIncident("I01", "Accident", 10, 3, 1, 0));
        m.addIncident(new FireIncident("I02", "Fire", 10, 4, 100, false));
        m.addIncident(new MedicalIncident("I03", "Another accident", 12, 2, 1, 0));

        ArrayList<ResponseUnit> before = m.getAvailableUnits();
        System.out.println("Available before dispatch: " + idsOfUnits(before));
        check("all 6 units are available at the start", before.size() == 6);

        m.dispatchBestUnit("I01");   // an ambulance becomes busy
        m.dispatchBestUnit("I02");   // the fire engine becomes busy

        ArrayList<ResponseUnit> after = m.getAvailableUnits();
        System.out.println("Available after 2 dispatches: " + idsOfUnits(after));

        HashSet<String> afterIds = new HashSet<String>();
        for (ResponseUnit u : after) afterIds.add(u.getId());

        check("the list is rebuilt on every call (now 4 units)", after.size() == 4);
        check("the first list was not changed by later events (still 6 units)", before.size() == 6);
        check("busy units are not in the list",
                !afterIds.contains("F01") && (afterIds.contains("U01") != afterIds.contains("U02")));
        boolean sameObjects = true;
        for (ResponseUnit u : after) if (u != m.findUnit(u.getId())) sameObjects = false;
        check("the list holds references to the objects stored in the manager", sameObjects);

        after.clear();
        check("clearing the returned list does not touch the manager's storage",
                m.getUnitCount() == 6 && m.getAvailableUnits().size() == 4);

        ArrayList<Incident> open = m.getIncidentsByStatus("OPEN");
        ArrayList<Incident> assigned = m.getIncidentsByStatus("ASSIGNED");
        ArrayList<Incident> resolved = m.getIncidentsByStatus("RESOLVED");
        System.out.println("OPEN: " + idsOfIncidents(open) + " | ASSIGNED: " + idsOfIncidents(assigned)
                + " | RESOLVED: " + idsOfIncidents(resolved));

        check("one OPEN incident (I03)", open.size() == 1 && open.get(0) == m.findIncident("I03"));
        check("two ASSIGNED incidents", assigned.size() == 2);
        check("no RESOLVED incidents yet", resolved.isEmpty());

        m.resolveIncident("I02");
        check("after resolving I02 the queries reflect it immediately",
                m.getIncidentsByStatus("RESOLVED").size() == 1 && m.getIncidentsByStatus("ASSIGNED").size() == 1);
        check("the status text is not case sensitive", m.getIncidentsByStatus("open").size() == 1);

        boolean badStatus = false;
        try {
            m.getIncidentsByStatus("FINISHED");
        } catch (InvalidOperationException e) {
            badStatus = true;
            System.out.println("   caught: " + e.getMessage());
        }
        check("an unknown status is rejected", badStatus);
    }

    // ---------------------------------------------------------------
    // TEST 5 - HashSet of distinct capabilities
    // ---------------------------------------------------------------
    private static void test5HashSet() {
        title("5", "HashSet");

        DispatchManager m = new DispatchManager();
        for (int i = 1; i <= 5; i++) m.addUnit(new Ambulance("A" + i, "Ambulance " + i, 100, 1.0, 80, 0));
        for (int i = 1; i <= 3; i++) m.addUnit(new FireEngine("F" + i, "Fire Engine " + i, 80, 1.0, 150, 3000));
        for (int i = 1; i <= 2; i++) m.addUnit(new SearchDrone("D" + i, "Search Drone " + i, 100, 100));
        for (int i = 1; i <= 4; i++) m.addUnit(new RepairVan("R" + i, "Repair Van " + i, 90, 1.0, 100, 30));

        HashSet<String> capabilities = m.getDistinctCapabilities();
        System.out.println("14 units, distinct capabilities: " + capabilities);

        HashSet<String> expected = new HashSet<String>();
        Collections.addAll(expected, "MEDICAL", "FIRE", "SEARCH", "REPAIR");

        check("14 units give only 4 capability entries", m.getUnitCount() == 14 && capabilities.size() == 4);
        check("the set contains exactly MEDICAL, FIRE, SEARCH and REPAIR", capabilities.equals(expected));

        for (int i = 1; i <= 5; i++) m.removeUnit("A" + i);
        check("when the last ambulance leaves, MEDICAL disappears (the set is rebuilt from the objects)",
                !m.getDistinctCapabilities().contains("MEDICAL") && m.getDistinctCapabilities().size() == 3);

        m.addUnit(new SecurityResponseUnit("S1", "Security 1", 95, 1.0, 120, 20));
        m.addUnit(new SecurityResponseUnit("S2", "Security 2", 95, 1.0, 120, 20));
        check("a new unit type adds its own capability automatically (SECURITY, only once)",
                m.getDistinctCapabilities().contains("SECURITY") && m.getDistinctCapabilities().size() == 4);
    }

    // ---------------------------------------------------------------
    // TEST 6 - Unit sorting by distance travelled
    // ---------------------------------------------------------------
    private static void test6UnitSorting() {
        title("6", "Unit Sorting");

        DispatchManager m = new DispatchManager();
        // Deliberately inserted in a scrambled order.
        m.addUnit(new Ambulance("U05", "Ambulance 5", 100, 1.0, 80, 0));
        m.addUnit(new Ambulance("U03", "Ambulance 3", 100, 1.0, 80, 0));
        m.addUnit(new SearchDrone("D01", "Drone 1", 100, 100));
        m.addUnit(new Ambulance("U01", "Ambulance 1", 100, 1.0, 80, 0));
        m.addUnit(new Ambulance("U04", "Ambulance 4", 100, 1.0, 80, 0));
        m.addUnit(new Ambulance("U02", "Ambulance 2", 100, 1.0, 80, 0));

        m.findUnit("U05").move(30);
        m.findUnit("U02").move(50);
        m.findUnit("U03").move(50);      // ties with U02 and D01
        m.findUnit("D01").move(50);      // a different subtype, same distance
        m.findUnit("U01").move(10);
        // U04 has not travelled at all.

        ArrayList<ResponseUnit> sorted = m.getUnitsSortedByDistance();
        System.out.println("Sorted: " + idsOfUnits(sorted));
        System.out.println("(distances: D01=50 U02=50 U03=50 U05=30 U01=10 U04=0)");

        check("distance descending, equal distances by ascending ID: D01 U02 U03 U05 U01 U04",
                idsOfUnits(sorted).equals("D01 U02 U03 U05 U01 U04"));
        check("the tie between D01, U02 and U03 was broken by ID",
                sorted.get(0).getId().equals("D01") && sorted.get(1).getId().equals("U02")
                        && sorted.get(2).getId().equals("U03"));
        check("sorting used a temporary list: the map still holds all 6 units", m.getUnitCount() == 6);
        check("sorting twice gives the same answer",
                idsOfUnits(m.getUnitsSortedByDistance()).equals(idsOfUnits(sorted)));

        m.displayUnitsSortedByDistance();
    }

    // ---------------------------------------------------------------
    // TEST 7 - Incident sorting by priority
    // ---------------------------------------------------------------
    private static void test7IncidentSorting() {
        title("7", "Incident Sorting");

        DispatchManager m = new DispatchManager();
        // Inserted in a scrambled order on purpose.
        m.addIncident(new SearchIncident("I35", "Missing child", 7, 1, 1, 2));          // weight 6
        m.addIncident(new MedicalIncident("I31", "Crash far away", 10, 4, 3, 1));        // weight 27, 10 km
        m.addIncident(new MedicalIncident("I33", "Crash nearby (B)", 5, 4, 3, 1));       // weight 27, 5 km
        m.addIncident(new Incident("I36", "General emergency", 4, 5));                   // weight 25
        m.addIncident(new FireIncident("I34", "Gas station fire", 9, 5, 50, true));      // the highest weight
        m.addIncident(new MedicalIncident("I32", "Crash nearby (A)", 5, 4, 3, 1));       // weight 27, 5 km

        for (Incident in : m.getIncidentsSortedByPriority()) {
            System.out.println("   " + in.getId() + "  weight=" + in.getPriorityWeight()
                    + "  distance=" + in.getDistanceFromBase());
        }

        ArrayList<Incident> sorted = m.getIncidentsSortedByPriority();
        check("order is I34 I32 I33 I31 I36 I35", idsOfIncidents(sorted).equals("I34 I32 I33 I31 I36 I35"));
        check("highest priority first (the hazardous fire)", sorted.get(0).getId().equals("I34"));
        check("equal priority: the incident closer to the base comes first (I32/I33 before I31)",
                sorted.indexOf(m.findIncident("I32")) < sorted.indexOf(m.findIncident("I31"))
                        && sorted.indexOf(m.findIncident("I33")) < sorted.indexOf(m.findIncident("I31")));
        check("equal priority and distance: ascending ID (I32 before I33)",
                sorted.indexOf(m.findIncident("I32")) < sorted.indexOf(m.findIncident("I33")));
        check("the lowest priority comes last", sorted.get(sorted.size() - 1).getId().equals("I35"));
        check("the incident map was not rearranged or reduced", m.getIncidentCount() == 6);

        m.displayIncidentsSortedByPriority();
    }

    // ---------------------------------------------------------------
    // TEST 8 - Polymorphic dispatch still works after the migration
    // ---------------------------------------------------------------
    private static void test8Dispatch() {
        title("8", "Dispatch");

        DispatchManager m = new DispatchManager();
        // Scrambled insertion order; HashMap iteration order must not matter.
        m.addUnit(new Ambulance("U07", "Slow Ambulance", 40, 1.0, 80, 0));
        m.addUnit(new SearchDrone("D01", "Drone", 100, 100));
        m.addUnit(new Ambulance("U09", "Twin B", 100, 1.0, 80, 0));
        m.addUnit(new FireEngine("F01", "Engine", 80, 1.0, 150, 3000));
        m.addUnit(new Ambulance("U08", "Fast Ambulance", 120, 1.0, 80, 0));
        m.addUnit(new Ambulance("U06", "Twin A", 100, 1.0, 80, 0));
        m.addUnit(new SecurityResponseUnit("S01", "Security", 95, 1.0, 120, 20));

        m.addIncident(new MedicalIncident("I01", "Cardiac arrest", 30, 4, 1, 1));
        System.out.println("The fastest ambulance (U08) must win on score:");
        m.displayDispatchCandidates("I01");
        ResponseUnit first = m.dispatchBestUnit("I01");
        check("the lowest score wins (U08)", first.getId().equals("U08"));
        check("only that ambulance became busy", !first.isAvailable() && m.findUnit("U06").isAvailable());

        m.addIncident(new MedicalIncident("I02", "Fall injury", 25, 3, 2, 0));
        System.out.println("U06 and U09 are identical, so their scores are equal:");
        m.displayDispatchCandidates("I02");
        ResponseUnit second = m.dispatchBestUnit("I02");
        check("equal scores: the smaller ID wins (U06), whatever the map order is", second.getId().equals("U06"));

        m.addIncident(new FireIncident("I03", "Warehouse fire", 15, 4, 200, false));
        m.addIncident(new SearchIncident("I04", "Missing hikers", 20, 4, 3, 12));
        m.addIncident(new SecurityIncident("I05", "Armed intruder", 8, 4, 3, 40));
        check("the fire incident goes to the fire engine", m.dispatchBestUnit("I03").getId().equals("F01"));
        check("the search incident goes to the drone", m.dispatchBestUnit("I04").getId().equals("D01"));
        check("the security incident goes to the security unit", m.dispatchBestUnit("I05").getId().equals("S01"));

        m.addIncident(new FireIncident("I06", "Second fire", 10, 3, 100, false));
        boolean noFireUnit = false;
        try {
            m.dispatchBestUnit("I06");
        } catch (NoSuitableUnitException e) {
            noFireUnit = true;
            System.out.println("   caught: " + e.getMessage());
        }
        check("the only fire engine is busy, so the next fire cannot be served", noFireUnit);
        check("that incident stays OPEN", m.findIncident("I06").isOpen());

        m.resolveIncident("I03");
        check("after the fire is resolved the engine is available again",
                m.findUnit("F01").isAvailable() && m.findIncident("I03").isResolved());
        check("... and can take the next fire", m.dispatchBestUnit("I06").getId().equals("F01"));
        check("move() resolved polymorphically: ambulance distance recorded",
                m.findUnit("U08").getTotalDistanceTravelled() == 30.0);
    }

    // ---------------------------------------------------------------
    // TEST 9 - Save and load a non-trivial state
    // ---------------------------------------------------------------
    private static void test9SaveAndLoad() {
        title("9", "Save and Load");

        DispatchManager first = new DispatchManager();
        first.addUnit(new Ambulance("U01", "Central Ambulance", 100, 1.10, 75, 0));
        first.addUnit(new FireEngine("F01", "Central Fire Engine", 80, 1.20, 140, 2800));
        first.addUnit(new RepairVan("R01", "Repair Van 1", 90, 1.10, 90, 25));
        first.addUnit(new SearchDrone("D01", "Search Drone 1", 100, 85));
        first.addUnit(new SecurityResponseUnit("S01", "Security Response 1", 95, 1.15, 110, 18));
        first.addUnit(new units.GroundResponseUnit("G01", "Generic Pipe | Unit", 70, 1.3));

        first.addIncident(new MedicalIncident("I01", "Road accident", 12, 4, 2, 1));
        first.addIncident(new FireIncident("I02", "Warehouse fire", 18, 5, 500, true));
        first.addIncident(new InfrastructureIncident("I03", "Power outage", 10, 3, 1200, true));
        first.addIncident(new SearchIncident("I04", "Missing hikers", 20, 4, 3, 12));
        first.addIncident(new SecurityIncident("I05", "Armed intruder", 8, 4, 3, 40));
        first.addIncident(new Incident("I06", "General problem | with a pipe", 5, 2));

        first.dispatchBestUnit("I01");     // U01 busy, I01 ASSIGNED
        first.dispatchBestUnit("I04");
        first.resolveIncident("I04");      // D01 completed one incident, battery used
        first.dispatchBestUnit("I05");     // S01 busy, kits reserved at resolution

        // A temporary prefix keeps the supplied sample_*.csv files untouched.
        first.saveState(TEMP_PREFIX);

        DispatchManager second = new DispatchManager();
        second.loadState(TEMP_PREFIX);

        check("six units were loaded into the HashMap", second.getUnitCount() == 6);
        check("six incidents were loaded into the HashMap", second.getIncidentCount() == 6);
        check("the ambulance came back as an Ambulance", second.findUnit("U01") instanceof Ambulance);
        check("the fire engine came back as a FireEngine", second.findUnit("F01") instanceof FireEngine);
        check("the drone came back as a SearchDrone", second.findUnit("D01") instanceof SearchDrone);
        check("the security unit came back as a SecurityResponseUnit",
                second.findUnit("S01") instanceof SecurityResponseUnit);
        check("a plain ground unit with a '|' in its name survived",
                second.findUnit("G01").getName().equals("Generic Pipe | Unit"));
        check("the busy unit is still busy with I01",
                !second.findUnit("U01").isAvailable() && "I01".equals(second.findUnit("U01").getAssignedIncidentId()));
        check("I01 is ASSIGNED, I04 is RESOLVED, I02 is OPEN",
                second.findIncident("I01").isAssigned() && second.findIncident("I04").isResolved()
                        && second.findIncident("I02").isOpen());
        check("the completed counter survived", second.findUnit("D01").getCompletedIncidents() == 1);
        check("the distance travelled survived",
                second.findUnit("D01").getTotalDistanceTravelled() == first.findUnit("D01").getTotalDistanceTravelled());
        check("the used-up battery survived", ((SearchDrone) second.findUnit("D01")).getBatteryLevel() < 85.0);
        check("the used-up fuel survived", ((Ambulance) second.findUnit("U01")).getFuelLevel() < 75.0);
        check("the assignment link of I05 survived",
                "S01".equals(second.findIncident("I05").getAssignedUnitId()));

        boolean everythingEqual = true;
        for (ResponseUnit u : first.getUnitsSortedByDistance()) {
            ResponseUnit copy = second.findUnit(u.getId());
            if (copy == null || !copy.displayInfo().equals(u.displayInfo())) everythingEqual = false;
        }
        for (Incident in : first.getIncidentsSortedByPriority()) {
            Incident copy = second.findIncident(in.getId());
            if (copy == null || !copy.displayInfo().equals(in.displayInfo())) everythingEqual = false;
        }
        check("every unit and incident is identical after the round trip (all fields, resources, assignments)",
                everythingEqual);

        // The file format must not depend on the order of the records: reverse every line and load again.
        try {
            reverseLines(TEMP_PREFIX + "_units.csv", "a2_reversed_units.csv");
            reverseLines(TEMP_PREFIX + "_incidents.csv", "a2_reversed_incidents.csv");
        } catch (IOException e) {
            System.out.println("   (could not prepare the reversed files: " + e.getMessage() + ")");
        }
        DispatchManager third = new DispatchManager();
        third.loadState("a2_reversed");
        boolean sameAfterReverse = third.getUnitCount() == 6 && third.getIncidentCount() == 6;
        for (ResponseUnit u : first.getUnitsSortedByDistance()) {
            ResponseUnit copy = third.findUnit(u.getId());
            if (copy == null || !copy.displayInfo().equals(u.displayInfo())) sameAfterReverse = false;
        }
        check("the same state is rebuilt when the records appear in reverse order in the files", sameAfterReverse);
        deleteQuietly("a2_reversed");

        deleteQuietly(TEMP_PREFIX);
        System.out.println("The state was written to " + TEMP_PREFIX + "_units.csv and "
                + TEMP_PREFIX + "_incidents.csv and those temporary files were deleted afterwards;\n"
                + "the supplied sample_units.csv / sample_incidents.csv files were not modified.");
    }

    private static void reverseLines(String from, String to) throws IOException {
        ArrayList<String> lines = new ArrayList<String>();
        try (BufferedReader in = new BufferedReader(new FileReader(from))) {
            String line;
            while ((line = in.readLine()) != null) lines.add(line);
        }
        Collections.reverse(lines);
        try (PrintWriter out = new PrintWriter(new FileWriter(to))) {
            for (String line : lines) out.println(line);
        }
    }

    // ---------------------------------------------------------------
    // TEST 9b - Loading errors are reported, never an uncontrolled crash
    // ---------------------------------------------------------------
    private static void test9bLoadingErrors() {
        title("9b", "Loading errors (missing file, malformed record, duplicate ID, bad number, unknown type)");

        // ---- missing file ----
        DispatchManager m = new DispatchManager();
        m.addUnit(new Ambulance("KEEP", "Existing unit", 100, 1.0, 80, 0));
        boolean missingHandled = false;
        try {
            m.loadState("a2_this_file_does_not_exist");
        } catch (InvalidOperationException e) {
            missingHandled = true;
            System.out.println("   caught: " + e.getMessage());
        }
        check("a missing file gives a clear error message", missingHandled);
        check("... and the state already in memory is untouched",
                m.getUnitCount() == 1 && m.findUnit("KEEP") != null);

        // ---- a file full of bad records ----
        try (PrintWriter out = new PrintWriter(new FileWriter("a2_bad_units.csv"))) {
            out.println("AMBULANCE|U01|Good Ambulance|100.0|1.1|0.0|true||0|80.0|-1.0|-1.0|-1|0");
            out.println("AMBULANCE|U02|Too few fields|100.0|1.1");                                   // malformed record
            out.println("AMBULANCE|U01|Duplicate of U01|100.0|1.1|0.0|true||0|80.0|-1.0|-1.0|-1|0");    // duplicate ID
            out.println("AMBULANCE|U03|Bad number|fast|1.1|0.0|true||0|80.0|-1.0|-1.0|-1|0");          // invalid numeric value
            out.println("TANK|U04|Unknown type|100.0|1.1|0.0|true||0|80.0|-1.0|-1.0|-1|0");           // unknown object type
            out.println("FIRE_ENGINE|F01|Good Fire Engine|80.0|1.2|0.0|true||0|140.0|-1.0|2800.0|-1|-1");
            out.println("AMBULANCE|U05|Busy without incident|100.0|1.1|0.0|false||0|80.0|-1.0|-1.0|-1|0"); // inconsistent state
        } catch (IOException e) {
            System.out.println("   (could not create the bad unit file: " + e.getMessage() + ")");
        }
        try (PrintWriter out = new PrintWriter(new FileWriter("a2_bad_incidents.csv"))) {
            out.println("MEDICAL|I01|Good incident|12.0|4|OPEN||2|1");
            out.println("MEDICAL|I01|Duplicate incident|12.0|4|OPEN||2|1");                            // duplicate ID
            out.println("FIRE|I02|Bad severity|18.0|high|OPEN||500.0|true");                           // invalid numeric value
            out.println("ALIEN|I03|Unknown type|10.0|3|OPEN||1|1");                                    // unknown object type
            out.println("this line is not a record at all");                                          // malformed record
            out.println("SEARCH|I04|Good search|20.0|4|RESOLVED|D01|3|12.0");
        } catch (IOException e) {
            System.out.println("   (could not create the bad incident file: " + e.getMessage() + ")");
        }

        DispatchManager loaded = new DispatchManager();
        boolean noCrash = true;
        try {
            loaded.loadState("a2_bad");
        } catch (RuntimeException e) {
            noCrash = false;
            System.out.println("   unexpected: " + e);
        }
        check("a file full of bad records does not crash the program", noCrash);
        check("only the 2 good unit records were loaded",
                loaded.getUnitCount() == 2 && loaded.findUnit("U01") != null && loaded.findUnit("F01") != null);
        check("the first of the two duplicate IDs was kept (not overwritten)",
                loaded.findUnit("U01").getName().equals("Good Ambulance"));
        check("only the 2 good incident records were loaded",
                loaded.getIncidentCount() == 2 && loaded.findIncident("I01") != null && loaded.findIncident("I04") != null);
        deleteQuietly("a2_bad");
    }

    // ---------------------------------------------------------------
    // TEST 10 - The Assignment 1 individual extension (Security Response)
    // ---------------------------------------------------------------
    private static void test10Extension() {
        title("10", "Assignment 1 Extension - Security Response with collections");

        DispatchManager m = new DispatchManager();
        SecurityResponseUnit good = new SecurityResponseUnit("S15", "Security Alpha", 95, 1.0, 120, 20);
        SecurityResponseUnit weak = new SecurityResponseUnit("S16", "Security Bravo", 95, 1.0, 120, 2);
        m.addUnit(good);
        m.addUnit(weak);
        m.addUnit(new Ambulance("A15", "Ambulance", 100, 1.0, 80, 0));      // wrong capability

        SecurityIncident small = new SecurityIncident("I25", "Armed intruder in mall", 10, 4, 3, 40);
        SecurityIncident big = new SecurityIncident("I26", "Large scale riot", 10, 5, 5, 900);
        m.addIncident(small);
        m.addIncident(big);

        // storage and lookup
        check("the security unit and incident are found by ID",
                m.findUnit("S15") == good && m.findIncident("I25") == small);

        // querying
        boolean securityInAvailable = false;
        for (ResponseUnit u : m.getAvailableUnits()) if (u == good) securityInAvailable = true;
        check("getAvailableUnits() includes the security unit", securityInAvailable);
        check("getIncidentsByStatus(\"OPEN\") includes the security incidents",
                m.getIncidentsByStatus("OPEN").contains(small) && m.getIncidentsByStatus("OPEN").contains(big));

        // HashSet
        check("the SECURITY capability appears in the distinct capabilities automatically",
                m.getDistinctCapabilities().contains("SECURITY") && m.getDistinctCapabilities().size() == 2);

        // sorting
        ArrayList<Incident> byPriority = m.getIncidentsSortedByPriority();
        System.out.println("Incidents by priority: " + idsOfIncidents(byPriority)
                + "   (I25 weight " + small.getPriorityWeight() + ", I26 weight " + big.getPriorityWeight() + ")");
        check("security incidents are sorted with their own priority formula (I26 before I25)",
                idsOfIncidents(byPriority).equals("I26 I25"));

        // dispatch
        System.out.println("I25 needs " + small.getWorkload() + " equipment kits. S15 has 20, S16 has only 2.");
        m.displayDispatchCandidates("I25");
        ResponseUnit chosen = m.dispatchBestUnit("I25");
        check("the properly equipped unit S15 is chosen", chosen == good);
        m.resolveIncident("I25");
        int expectedLeft = 20 - (int) Math.ceil(small.getWorkload());
        check("equipment kits were used up polymorphically", good.getSupplyLevel() == expectedLeft);

        boolean noUnit = false;
        try {
            m.dispatchBestUnit("I26");
        } catch (NoSuitableUnitException e) {
            noUnit = true;
            System.out.println("   caught: " + e.getMessage());
        }
        check("the oversized riot cannot be served by any unit", noUnit);

        // unit sorting
        ArrayList<ResponseUnit> byDistance = m.getUnitsSortedByDistance();
        check("the security unit that travelled 20 km is first in the distance ordering",
                byDistance.get(0) == good && good.getTotalDistanceTravelled() == 20.0);

        // persistence
        m.saveState("a2_ext");
        DispatchManager reloaded = new DispatchManager();
        reloaded.loadState("a2_ext");
        deleteQuietly("a2_ext");
        check("the security unit is rebuilt as a SecurityResponseUnit with its remaining kits",
                reloaded.findUnit("S15") instanceof SecurityResponseUnit
                        && ((SecurityResponseUnit) reloaded.findUnit("S15")).getSupplyLevel() == expectedLeft);
        check("the security incidents are rebuilt as SecurityIncidents with their state",
                reloaded.findIncident("I25") instanceof SecurityIncident && reloaded.findIncident("I25").isResolved()
                        && reloaded.findIncident("I26") instanceof SecurityIncident && reloaded.findIncident("I26").isOpen());

        System.out.println(m.generateReport());
    }

    // ===============================================================
    //            PART B - ASSIGNMENT 1 SCENARIOS (carried over)
    // ===============================================================

    // ---------------------------------------------------------------
    // TEST 1 - many different subclasses inside one ResponseUnit map
    // ---------------------------------------------------------------
    private static void test1() {
        title(1, "Heterogeneous collection");

        DispatchManager m = new DispatchManager();
        m.addUnit(new Ambulance("U01", "Central Ambulance", 100, 1.10, 80, 0));
        m.addUnit(new FireEngine("U02", "Central Fire Engine", 80, 1.20, 150, 3000));
        m.addUnit(new RepairVan("U03", "Repair Van 1", 90, 1.10, 100, 30));
        m.addUnit(new SearchDrone("U04", "Search Drone 1", 100, 100));
        m.addUnit(new SecurityResponseUnit("U05", "Security Unit 1", 95, 1.15, 120, 20));

        System.out.println("Five different subclasses are stored in one HashMap<String, ResponseUnit>.");
        System.out.println("The same method calls give different answers:");

        String[] ids = {"U01", "U02", "U03", "U04", "U05"};
        for (int i = 0; i < ids.length; i++) {
            ResponseUnit u = m.findUnit(ids[i]);          // the variable type is ResponseUnit
            System.out.println("   " + u.getId()
                    + "  class = " + u.getClass().getSimpleName()
                    + "  capability = " + u.getCapability()
                    + "  time for 50 km = " + u.estimateArrivalTime(50) + " h");
        }

        System.out.println("Movement messages also differ:");
        m.findUnit("U01").move(10);
        m.findUnit("U04").move(10);

        check("all five units are in the map", m.getUnitCount() == 5);
        check("the drone is faster than a road unit over the same distance",
                m.findUnit("U04").estimateArrivalTime(50) < m.findUnit("U01").estimateArrivalTime(50));
    }

    // ---------------------------------------------------------------
    // TEST 4 - removal from the map, and the restrictions on busy objects
    // ---------------------------------------------------------------
    private static void test4() {
        title(4, "Removal and removal restrictions");

        DispatchManager m = new DispatchManager();
        m.addUnit(new Ambulance("U01", "A1", 100, 1.0, 80, 0));
        m.addUnit(new Ambulance("U02", "A2", 100, 1.0, 80, 0));
        m.addUnit(new Ambulance("U03", "A3", 100, 1.0, 80, 0));
        m.addUnit(new Ambulance("U04", "A4", 100, 1.0, 80, 0));

        System.out.println("Before removal : U01 U02 U03 U04 (stored in a HashMap, no shifting needed)");
        m.removeUnit("U02");

        String left = "";
        String[] ids = {"U01", "U02", "U03", "U04"};
        for (int i = 0; i < ids.length; i++) {
            if (m.findUnit(ids[i]) != null) {
                left = left + ids[i] + " ";
            }
        }
        System.out.println("After removing U02 : " + left);

        check("three units are left", m.getUnitCount() == 3);
        check("U02 is gone but the others are still there",
                m.findUnit("U02") == null
                        && m.findUnit("U01") != null
                        && m.findUnit("U03") != null
                        && m.findUnit("U04") != null);

        // A unit that is out on a job, and its incident, cannot be deleted.
        m.addUnit(new SearchDrone("D01", "Drone", 100, 100));
        m.addIncident(new SearchIncident("I01", "Missing hikers", 20, 4, 3, 12));
        m.dispatchBestUnit("I01");

        boolean unitBlocked = false;
        try {
            m.removeUnit("D01");
        } catch (InvalidOperationException e) {
            unitBlocked = true;
            System.out.println("   caught: " + e.getMessage());
        }

        boolean incidentBlocked = false;
        try {
            m.removeIncident("I01");
        } catch (InvalidOperationException e) {
            incidentBlocked = true;
            System.out.println("   caught: " + e.getMessage());
        }

        check("a busy unit cannot be removed", unitBlocked);
        check("an ASSIGNED incident cannot be removed", incidentBlocked);
    }

    // ---------------------------------------------------------------
    // TEST 5 - searching for IDs that do and do not exist
    // ---------------------------------------------------------------
    private static void test5() {
        title(5, "Search");

        DispatchManager m = new DispatchManager();
        m.addUnit(new RepairVan("R01", "Van", 90, 1.0, 100, 30));
        m.addIncident(new InfrastructureIncident("I09", "Power outage", 10, 3, 1200, true));

        ResponseUnit found = m.findUnit("R01");
        ResponseUnit missing = m.findUnit("R99");

        System.out.println("findUnit(\"R01\") -> " + (found == null ? "null" : found.getId()));
        System.out.println("findUnit(\"R99\") -> " + missing);
        System.out.println("findIncident(\"I09\") -> " + m.findIncident("I09").getId());
        System.out.println("findIncident(\"I99\") -> " + m.findIncident("I99"));

        check("an existing unit ID is found", found != null);
        check("a missing unit ID returns null", missing == null);
        check("an existing incident ID is found", m.findIncident("I09") != null);
        check("a missing incident ID returns null", m.findIncident("I99") == null);
    }

    // ---------------------------------------------------------------
    // TEST 6 - two units can both do the job, the better score wins
    // ---------------------------------------------------------------
    private static void test6() {
        title(6, "Dispatch selection");

        DispatchManager m = new DispatchManager();
        m.addUnit(new Ambulance("U06", "Slow Ambulance", 40, 1.0, 80, 0));
        m.addUnit(new Ambulance("U07", "Fast Ambulance", 120, 1.0, 80, 0));
        m.addIncident(new MedicalIncident("I10", "Cardiac arrest", 30, 4, 1, 1));

        System.out.println("Both ambulances can go. U07 is faster, so its score is lower.");
        m.displayDispatchCandidates("I10");

        ResponseUnit chosen = m.dispatchBestUnit("I10");
        check("the lower-scoring ambulance U07 was chosen", chosen.getId().equals("U07"));
    }

    // ---------------------------------------------------------------
    // TEST 7 - equal scores, smaller ID wins
    // ---------------------------------------------------------------
    private static void test7() {
        title(7, "Tie breaking");

        DispatchManager m = new DispatchManager();
        // U07 is added FIRST on purpose, so insertion order cannot be the reason U04 wins.
        m.addUnit(new Ambulance("U07", "Ambulance Seven", 100, 1.0, 80, 0));
        m.addUnit(new Ambulance("U04", "Ambulance Four", 100, 1.0, 80, 0));
        m.addIncident(new MedicalIncident("I11", "Fall injury", 25, 3, 2, 0));

        System.out.println("Both ambulances are identical, so both scores are equal.");
        m.displayDispatchCandidates("I11");

        ResponseUnit chosen = m.dispatchBestUnit("I11");
        check("U04 wins the tie even though U07 was added first",
                chosen.getId().equals("U04"));
    }

    // ---------------------------------------------------------------
    // TEST 8 - not enough fuel / not enough battery
    // ---------------------------------------------------------------
    private static void test8() {
        title(8, "Insufficient travel resource");

        DispatchManager m = new DispatchManager();
        // 2 litres at 12 km per litre = 24 km, but the round trip is 80 km.
        m.addUnit(new Ambulance("U08", "Nearly Empty Ambulance", 100, 1.0, 2, 0));
        // 10 battery units, but the mission needs 2*40*0.6 + 15 = 63 units.
        m.addUnit(new SearchDrone("D08", "Low Battery Drone", 100, 10));

        m.addIncident(new MedicalIncident("I12", "Distant accident", 40, 3, 1, 0));
        m.addIncident(new SearchIncident("I13", "Distant search", 40, 3, 2, 10));

        m.displayDispatchCandidates("I12");
        m.displayDispatchCandidates("I13");

        boolean fuelStopped = false;
        try {
            m.dispatchBestUnit("I12");
        } catch (NoSuitableUnitException e) {
            fuelStopped = true;
            System.out.println("   caught: " + e.getMessage());
        }

        boolean batteryStopped = false;
        try {
            m.dispatchBestUnit("I13");
        } catch (NoSuitableUnitException e) {
            batteryStopped = true;
            System.out.println("   caught: " + e.getMessage());
        }

        check("the ambulance was rejected because of fuel", fuelStopped);
        check("the drone was rejected because of battery", batteryStopped);
        check("both incidents are still OPEN",
                m.findIncident("I12").isOpen() && m.findIncident("I13").isOpen());
    }

    // ---------------------------------------------------------------
    // TEST 9 - not enough water / supplies / patient seats
    // ---------------------------------------------------------------
    private static void test9() {
        title(9, "Insufficient operational resource");

        DispatchManager m = new DispatchManager();
        m.addUnit(new FireEngine("F09", "Low Water Engine", 80, 1.0, 150, 100));  // needs 1600 litres
        m.addUnit(new RepairVan("R09", "Low Supply Van", 90, 1.0, 100, 1));       // needs 6 units
        m.addUnit(new Ambulance("A09", "Almost Full Ambulance", 100, 1.0, 80, 3));// 1 seat, 3 patients

        m.addIncident(new FireIncident("I14", "Warehouse fire", 10, 5, 500, true));
        m.addIncident(new InfrastructureIncident("I15", "Grid failure", 10, 3, 1200, true));
        m.addIncident(new MedicalIncident("I16", "Multi casualty crash", 10, 4, 3, 1));

        m.displayDispatchCandidates("I14");
        m.displayDispatchCandidates("I15");
        m.displayDispatchCandidates("I16");

        boolean waterStopped = false;
        try {
            m.dispatchBestUnit("I14");
        } catch (NoSuitableUnitException e) {
            waterStopped = true;
        }

        boolean supplyStopped = false;
        try {
            m.dispatchBestUnit("I15");
        } catch (NoSuitableUnitException e) {
            supplyStopped = true;
        }

        boolean seatStopped = false;
        try {
            m.dispatchBestUnit("I16");
        } catch (NoSuitableUnitException e) {
            seatStopped = true;
        }

        check("rejected because of water", waterStopped);
        check("rejected because of supplies", supplyStopped);
        check("rejected because of patient capacity", seatStopped);
    }

    // ---------------------------------------------------------------
    // TEST 10 - a unit that is already out on a job is skipped
    // ---------------------------------------------------------------
    private static void test10() {
        title(10, "Busy unit is ignored");

        DispatchManager m = new DispatchManager();
        m.addUnit(new Ambulance("U10", "Only Ambulance", 100, 1.0, 80, 0));
        m.addIncident(new MedicalIncident("I17", "First call", 10, 3, 1, 0));
        m.addIncident(new MedicalIncident("I18", "Second call", 10, 3, 1, 0));

        m.dispatchBestUnit("I17");
        System.out.println("U10 is now busy with I17. Now we look at I18:");
        m.displayDispatchCandidates("I18");

        boolean blocked = false;
        try {
            m.dispatchBestUnit("I18");
        } catch (NoSuitableUnitException e) {
            blocked = true;
            System.out.println("   caught: " + e.getMessage());
        }

        check("the busy ambulance was not sent again", blocked);
        check("I18 is still OPEN", m.findIncident("I18").isOpen());
    }

    // ---------------------------------------------------------------
    // TEST 11 - an incident nobody can handle
    // ---------------------------------------------------------------
    private static void test11() {
        title(11, "Unserviceable incident");

        DispatchManager m = new DispatchManager();
        m.addUnit(new Ambulance("U11", "Ambulance", 100, 1.0, 80, 0));
        m.addIncident(new FireIncident("I19", "Kitchen fire", 5, 2, 20, false));  // no fire unit exists
        m.addIncident(new MedicalIncident("I20", "Minor injury", 5, 1, 1, 0));    // can be handled

        m.displayUnserviceableIncidents();

        boolean noFireUnit = false;
        try {
            m.dispatchBestUnit("I19");
        } catch (NoSuitableUnitException e) {
            noFireUnit = true;
            System.out.println("   caught: " + e.getMessage());
        }

        check("the fire incident cannot be serviced", noFireUnit);
        check("the medical incident can be serviced", m.dispatchBestUnit("I20") != null);
    }

    // ---------------------------------------------------------------
    // TEST 12 - dispatch, resolve, and check everything that changed
    // ---------------------------------------------------------------
    private static void test12() {
        title(12, "Incident resolution");

        DispatchManager m = new DispatchManager();
        FireEngine engine = new FireEngine("F12", "Engine 12", 80, 1.0, 150, 3000);
        FireIncident fire = new FireIncident("I21", "Shop fire", 20, 2, 500, false);
        m.addUnit(engine);
        m.addIncident(fire);

        double waterBefore = engine.getWaterLevel();
        double fuelBefore = engine.getFuelLevel();
        int doneBefore = engine.getCompletedIncidents();
        double waterNeeded = fire.getWorkload();      // 300*2 + 0.2*500 = 700 litres

        m.dispatchBestUnit("I21");
        m.resolveIncident("I21");

        System.out.println("Water  : " + waterBefore + " -> " + engine.getWaterLevel()
                + "  (workload was " + waterNeeded + ")");
        System.out.println("Fuel   : " + fuelBefore + " -> " + engine.getFuelLevel()
                + "  (40 km round trip at 5 km/l = 8 litres)");
        System.out.println("Distance travelled : " + engine.getTotalDistanceTravelled() + " km");

        check("the water used equals the workload",
                waterBefore - engine.getWaterLevel() == waterNeeded);
        check("the fuel used covers the round trip",
                fuelBefore - engine.getFuelLevel() == 8.0);
        check("the unit went out and came back (40 km)",
                engine.getTotalDistanceTravelled() == 40.0);
        check("the unit is available again", engine.isAvailable());
        check("the unit has no assigned incident", engine.getAssignedIncidentId() == null);
        check("the completed counter went up", engine.getCompletedIncidents() == doneBefore + 1);
        check("the incident is RESOLVED", fire.isResolved());
        check("the incident still remembers its unit", "F12".equals(fire.getAssignedUnitId()));

        boolean cannotRedo = false;
        try {
            m.dispatchBestUnit("I21");
        } catch (InvalidOperationException e) {
            cannotRedo = true;
            System.out.println("   caught: " + e.getMessage());
        }
        check("a resolved incident cannot be dispatched again", cannotRedo);

        // An ambulance picks patients up and drops them off at base.
        Ambulance amb = new Ambulance("A12", "Ambulance 12", 100, 1.0, 80, 0);
        m.addUnit(amb);
        m.addIncident(new MedicalIncident("I22", "Two casualties", 10, 3, 2, 1));
        m.dispatchBestUnit("I22");
        m.resolveIncident("I22");
        check("the ambulance is empty again after returning to base",
                amb.getCurrentPatients() == 0);
    }

    // ---------------------------------------------------------------
    // TEST 13 - the same unit is used again after it comes back
    // ---------------------------------------------------------------
    private static void test13() {
        title(13, "Redispatch");

        DispatchManager m = new DispatchManager();
        m.addUnit(new Ambulance("U13", "Ambulance 13", 100, 1.0, 80, 0));
        m.addIncident(new MedicalIncident("I23", "First patient", 10, 3, 1, 0));
        m.addIncident(new MedicalIncident("I24", "Second patient", 15, 4, 2, 1));

        m.dispatchBestUnit("I23");
        m.resolveIncident("I23");

        ResponseUnit again = m.dispatchBestUnit("I24");
        m.resolveIncident("I24");

        check("the same unit took the second incident", again.getId().equals("U13"));
        check("it has now completed 2 incidents", m.findUnit("U13").getCompletedIncidents() == 2);
        check("distances added up (20 + 30 = 50 km)",
                m.findUnit("U13").getTotalDistanceTravelled() == 50.0);
    }

    // ---------------------------------------------------------------
    //  TEST 15 - Individual extension: Security Response
    // ---------------------------------------------------------------
    private static void test15() {
        title(15, "Individual extension - Security Response");

        DispatchManager m = new DispatchManager();
        SecurityResponseUnit good = new SecurityResponseUnit("S15", "Security Alpha", 95, 1.0, 120, 20);
        SecurityResponseUnit weak = new SecurityResponseUnit("S16", "Security Bravo", 95, 1.0, 120, 2);
        m.addUnit(good);
        m.addUnit(weak);
        m.addUnit(new Ambulance("A15", "Ambulance", 100, 1.0, 80, 0));   // wrong capability

        // ---- a dispatch that succeeds ----
        SecurityIncident small = new SecurityIncident("I25", "Armed intruder in mall", 10, 4, 3, 40);
        m.addIncident(small);
        System.out.println("I25 needs " + small.getWorkload()
                + " equipment kits. S15 has 20, S16 has only 2.");
        m.displayDispatchCandidates("I25");

        ResponseUnit chosen = m.dispatchBestUnit("I25");
        check("the properly equipped unit S15 was chosen", chosen.getId().equals("S15"));

        m.resolveIncident("I25");
        int expectedLeft = 20 - (int) Math.ceil(small.getWorkload());
        check("equipment was used up", good.getSupplyLevel() == expectedLeft);

        // ---- a dispatch that fails ----
        SecurityIncident big = new SecurityIncident("I26", "Large scale riot", 10, 5, 5, 900);
        m.addIncident(big);
        System.out.println("I26 needs " + big.getWorkload()
                + " equipment kits, which is more than any unit carries.");
        m.displayDispatchCandidates("I26");

        boolean noUnit = false;
        try {
            m.dispatchBestUnit("I26");
        } catch (NoSuitableUnitException e) {
            noUnit = true;
            System.out.println("   caught: " + e.getMessage());
        }
        check("no unit could take the oversized incident", noUnit);

        System.out.println(m.generateReport());
    }
}
