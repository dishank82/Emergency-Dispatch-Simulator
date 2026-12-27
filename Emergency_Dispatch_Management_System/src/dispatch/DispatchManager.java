package dispatch;

import capabilities.BatteryPowered;
import capabilities.FuelPowered;
import capabilities.PatientCarrier;
import capabilities.SupplyCarrier;
import capabilities.WaterCarrier;

import exceptions.DuplicateIdException;
import exceptions.InsufficientResourceException;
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
import units.GroundResponseUnit;
import units.RepairVan;
import units.ResponseUnit;
import units.SearchDrone;
import units.SecurityResponseUnit;

import java.io.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;

/**

 *
 *   HashMap<String, ResponseUnit>  units      - find / add / remove a unit by its ID
 *   HashMap<String, Incident>      incidents  - find / add / remove an incident by its ID
 *   ArrayList<T>                   (temporary) query results and sorted views
 *   HashSet<String>                (temporary) the distinct capabilities
 *
 * THREAD SAFETY (Assignment 4): the two maps and the unit / incident objects stored in them
 * are shared mutable state - the Swing event-dispatch thread (dispatch, add, report, load ...)
 * and the background response threads (resolveIncident) use the same DispatchManager. Every
 * method that reads or changes that state is therefore 'synchronized' on this manager, so the
 * several related changes of one operation (incident ASSIGNED -> RESOLVED, unit busy ->
 * available, assignedIncidentId cleared, completedIncidents incremented, resources updated)
 * happen as one indivisible step and no other thread can observe a half-finished state.
 * resolveIncident() is additionally ALL-OR-NOTHING: it snapshots the unit's resources before
 * the three resource-consuming steps and restores them if one fails, so even a failed
 * resolution cannot leave a unit half-updated.
 *
 * WHAT IS LOCKED AND WHY (nothing is locked "just in case"):
 *   WRITES   add/remove unit or incident, dispatchBestUnit, resolveIncident, refuelAll,
 *            rechargeAll, refillAllWater, restockAllSupplies, the commit part of loadState
 *            -> change several related fields; must be indivisible.
 *   READS THAT WALK THE MAPS OR SEVERAL OBJECTS (find*, getAvailableUnits, getIncidentsByStatus,
 *            sorted views, *Listing, generateReport, getDispatchPreview, getStatusCounts,
 *            getResponseStateLine, requireAssignedForResponse, getIncidentSeverity,
 *            getAssignedUnitId, getUnitCount/getIncidentCount)
 *            -> a HashMap must not be read while another thread changes it, and a report must
 *            not show "incident RESOLVED but unit still busy".
 *   NOT LOCKED: getPolicy() (final-after-construction reference), console display...()
 *            wrappers (delegate to locked methods), private helpers (caller holds the lock),
 *            static parsing/escaping helpers, file I/O of saveState/loadState (done outside
 *            the lock), and the whole GUI/controller/simulation code.
 * findUnit()/findIncident() return the live object: callers on other threads must not read its
 * fields while responses run; the GUI uses the String / int[] snapshot methods instead.
 * Listing / report / snapshot methods are synchronized too so they always show a consistent
 * snapshot (a HashMap must not be read while another thread changes it). Results leave this
 * class as Strings or int[] snapshots, so the GUI never has to read a unit / incident object
 * outside the lock.
 * Persistence is split so that the lock is held only for memory work: saveState() builds the
 * text of both files in one synchronized snapshot and writes the files afterwards; loadState()
 * reads and parses into local maps and takes the lock only to commit them.
 * NOT synchronized: getPolicy(), the console display...() wrappers (they only call
 * synchronized methods), private helpers (always called by a synchronized method, i.e. while
 * the lock is already held) and the static parsing / escaping utilities (no shared state).
 * Thread.sleep() is never called inside this class, so the lock is only held for a very short
 * time and a simulated response never blocks the rest of the application.
 *
 * Both maps are private and are never handed out, so no outside code can change the system
 * state without passing through the validation in this class. Query methods return NEW
 * collections that hold references to the objects stored in the maps.
 */
public class DispatchManager {

    private final HashMap<String, ResponseUnit> units;
    private final HashMap<String, Incident> incidents;
    private DispatchPolicy policy;

    public DispatchManager() {
        this(new DispatchPolicy());
    }

    public DispatchManager(DispatchPolicy policy) throws InvalidOperationException {
        if (policy == null)
            throw new InvalidOperationException("Dispatch policy cannot be null.");
        this.units = new HashMap<String, ResponseUnit>();
        this.incidents = new HashMap<String, Incident>();
        this.policy = policy;
    }

    public DispatchPolicy getPolicy() { return policy; }
    public synchronized int getUnitCount() { return units.size(); }
    public synchronized int getIncidentCount() { return incidents.size(); }

    /* ==== INSERTION==== */

    public synchronized void addUnit(ResponseUnit unit) throws InvalidOperationException, DuplicateIdException {
        if (unit == null) throw new InvalidOperationException("Response unit cannot be null.");
        if (units.containsKey(unit.getId()))
            throw new DuplicateIdException("Duplicate response-unit ID: " + unit.getId());
        units.put(unit.getId(), unit);
    }

    public synchronized void addIncident(Incident incident) throws InvalidOperationException, DuplicateIdException {
        if (incident == null) throw new InvalidOperationException("Incident cannot be null.");
        if (incidents.containsKey(incident.getId()))
            throw new DuplicateIdException("Duplicate incident ID: " + incident.getId());
        incidents.put(incident.getId(), incident);
    }

    /* ========= searching ========= */

    /** Direct HashMap lookup by ID; returns null when no such unit or incident exists. */
    public synchronized ResponseUnit findUnit(String id) {
        if (id == null) return null;
        return units.get(id);
    }

    
    public synchronized Incident findIncident(String id) {
        if (id == null) return null;
        return incidents.get(id);
    }

    /* ======================= removal ======================= */

    public synchronized void removeUnit(String id) throws InvalidOperationException {
        ResponseUnit unit = findUnit(id);
        if (unit == null) throw new InvalidOperationException("Response unit not found: " + id);
        if (!unit.isAvailable())
            throw new InvalidOperationException("Response unit " + id
                    + " is assigned to " + unit.getAssignedIncidentId() + " and cannot be removed.");
        units.remove(id);
    }

    public synchronized void removeIncident(String id) throws InvalidOperationException {
        Incident incident = findIncident(id);
        if (incident == null) throw new InvalidOperationException("Incident not found: " + id);
        if (incident.isAssigned())
            throw new InvalidOperationException("An ASSIGNED incident cannot be removed: " + id);
        incidents.remove(id);
    }

    /* ======================= ArrayList queries ======================= */

    /**
     * Builds, at the moment of the call, a new list of every available unit.
     * The list holds references to the very objects stored in the map; no permanent
     * "available units" list is kept anywhere.
     */
    public synchronized ArrayList<ResponseUnit> getAvailableUnits() {
        ArrayList<ResponseUnit> result = new ArrayList<ResponseUnit>();
        for (ResponseUnit unit : units.values()) {
            if (unit.isAvailable()) result.add(unit);
        }
        return result;
    }

    /**
     * Builds, at the moment of the call, a new list of every incident whose status equals
     * the requested status (OPEN, ASSIGNED or RESOLVED; case-insensitive).
     */
    public synchronized ArrayList<Incident> getIncidentsByStatus(String status) throws InvalidOperationException {
        if (status == null || status.trim().isEmpty())
            throw new InvalidOperationException("Status cannot be empty.");
        String wanted = status.trim().toUpperCase();
        if (!Incident.OPEN.equals(wanted) && !Incident.ASSIGNED.equals(wanted) && !Incident.RESOLVED.equals(wanted))
            throw new InvalidOperationException("Unknown status '" + status
                    + "'. Use OPEN, ASSIGNED or RESOLVED.");

        ArrayList<Incident> result = new ArrayList<Incident>();
        for (Incident incident : incidents.values()) {
            if (wanted.equals(incident.getStatus())) result.add(incident);
        }
        return result;
    }

    /* ======================= HashSet of distinct capabilities ======================= */

    /**
     * The different capabilities currently represented among the registered units.
     * Names come from each unit's own (overridden) getCapability()
     * and any new unit type appears automatically. The HashSet removes duplicates.
     */
    public synchronized HashSet<String> getDistinctCapabilities() {
        HashSet<String> capabilities = new HashSet<String>();
        for (ResponseUnit unit : units.values()) {
            capabilities.add(unit.getCapability());
        }
        return capabilities;
    }

    /* ======================= Comparator based sorted views ======================= */

    /** Temporary sorted copy: distance travelled descending, then ID ascending. */
    public synchronized ArrayList<ResponseUnit> getUnitsSortedByDistance() {
        ArrayList<ResponseUnit> sortedUnits = new ArrayList<ResponseUnit>(units.values());
        Collections.sort(sortedUnits, new UnitDistanceComparator());
        return sortedUnits;
    }

    /** Temporary sorted copy: priority descending, then distance ascending, then ID ascending. */
    public synchronized ArrayList<Incident> getIncidentsSortedByPriority() {
        ArrayList<Incident> sortedIncidents = new ArrayList<Incident>(incidents.values());
        sortedIncidents.sort(new IncidentPriorityComparator());
        return sortedIncidents;
    }

    /** Temporary copy in ascending ID order, used only to give stable, readable output. */
    private ArrayList<ResponseUnit> unitsInIdOrder() {
        ArrayList<ResponseUnit> list = new ArrayList<ResponseUnit>(units.values());
        Collections.sort(list, new Comparator<ResponseUnit>() {
            @Override
            public int compare(ResponseUnit a, ResponseUnit b) { return a.getId().compareTo(b.getId()); }
        });
        return list;
    }

    private ArrayList<Incident> incidentsInIdOrder() {
        ArrayList<Incident> list = new ArrayList<Incident>(incidents.values());
        Collections.sort(list, new Comparator<Incident>() {
            @Override
            public int compare(Incident a, Incident b) { return a.getId().compareTo(b.getId()); }
        });
        return list;
    }

    /* ======================= automatic dispatch ======================= */

    /**
     * Selects the eligible unit with the lowest dispatch score and sends it to the incident.
     *
     * The loop below is completely free of unit-subtype tests: every decision is taken by
     * an overridden method invoked through a ResponseUnit reference. HashMap iteration
     * order is unspecified, so the result must never depend on it: the lowest score wins and
     * equal scores are resolved by the smaller unit ID, which is independent of the order.
     */
    public synchronized ResponseUnit dispatchBestUnit(String incidentId)
            throws InvalidOperationException, NoSuitableUnitException, InsufficientResourceException {

        Incident incident = requireOpenIncident(incidentId);

        ResponseUnit best = null;
        double bestScore = 0.0;

        for (ResponseUnit unit : units.values()) {

            if (!unit.isAvailable()) continue;
            if (!unit.canHandle(incident)) continue;
            if (!unit.hasResourcesFor(incident)) continue;

            double score = unit.calculateDispatchScore(incident, policy);

            if (best == null
                    || score < bestScore
                    || (Double.compare(score, bestScore) == 0
                        && unit.getId().compareTo(best.getId()) < 0)) {
                best = unit;
                bestScore = score;
            }
        }

        if (best == null)
            throw new NoSuitableUnitException("No suitable available response unit for incident " + incidentId + ".");

        best.assignIncident(incident.getId());
        incident.assignUnit(best.getId());

        try {
            // Runtime polymorphism: move() consumes fuel, battery or nothing at all.
            best.move(incident.getDistanceFromBase());
        } catch (RuntimeException e) {
            // Roll the assignment back so a failed journey never leaves the system inconsistent.
            best.releaseIncident();
            incident.restoreState(Incident.OPEN, null);
            throw e;
        }

        System.out.println("DISPATCHED: " + best.getId() + " -> " + incident.getId() + " (score " + bestScore + ")");
        return best;
    }

    /**
     * Preview of the dispatch decision, returned as text so that any front end (console or GUI)
     * can show it. Every unit is listed with the reason it is or is not a candidate. Nothing is
     * actually dispatched.
     */
    public synchronized String getDispatchPreview(String incidentId) throws InvalidOperationException {
        Incident incident = requireOpenIncident(incidentId);
        StringBuilder sb = new StringBuilder();

        sb.append('\n');
        sb.append("Incident: ").append(incident.getId()).append('\n');
        sb.append("Description: ").append(incident.getDescription()).append('\n');
        sb.append("Severity: ").append(incident.getSeverity()).append('\n');
        sb.append("Required capability: ").append(incident.getRequiredCapability()).append('\n');
        sb.append("Workload: ").append(incident.getWorkload()).append('\n');

        if (units.isEmpty()) {
            sb.append("(no response units registered)\n");
            sb.append("Best candidate: None\n");
            return sb.toString();
        }

        ResponseUnit best = null;
        double bestScore = 0.0;

        // Listed in ID order only so the printed trace is stable; the choice itself does not depend on it.
        for (ResponseUnit unit : unitsInIdOrder()) {

            if (!unit.isAvailable()) {
                sb.append(unit.getId()).append(" REJECTED  Currently assigned to ")
                  .append(unit.getAssignedIncidentId()).append('\n');
                continue;
            }

            String reason = unit.getRejectionReason(incident, policy);
            if (!ResponseUnit.ELIGIBLE.equals(reason)) {
                sb.append(unit.getId()).append(" REJECTED  ").append(reason).append('\n');
                continue;
            }

            double score = unit.calculateDispatchScore(incident, policy);
            sb.append(unit.getId()).append(" ELIGIBLE  Score = ").append(score).append('\n');

            if (best == null || score < bestScore
                    || (Double.compare(score, bestScore) == 0
                        && unit.getId().compareTo(best.getId()) < 0)) {
                best = unit;
                bestScore = score;
            }
        }

        sb.append(best == null
            ? "Best candidate: None"
            : "Best candidate: " + best.getId() + " (score " + bestScore + ")").append('\n');
        return sb.toString();
    }

    /** Console version of the dispatch preview (Assignment 2 menu option 11). */
    public void displayDispatchCandidates(String incidentId) throws InvalidOperationException {
        System.out.print(getDispatchPreview(incidentId));
    }

    private Incident requireOpenIncident(String incidentId) throws InvalidOperationException {
        Incident incident = findIncident(incidentId);
        if (incident == null)
            throw new InvalidOperationException("Incident not found: " + incidentId);
        if (!incident.isOpen())
            throw new InvalidOperationException("Incident " + incidentId
                    + " is " + incident.getStatus() + "; only OPEN incidents can be dispatched.");
        return incident;
    }

    /**
     * Assignment 4: checks that a response simulation may be started for this incident.
     * The incident must exist, must already have been successfully dispatched (status ASSIGNED)
     * and its assigned response unit must still be registered. An OPEN incident is rejected.
     * Returns the ID of the unit that is handling the incident. Nothing is changed.
     */
    public synchronized String requireAssignedForResponse(String incidentId) throws InvalidOperationException {
        Incident incident = findIncident(incidentId);
        if (incident == null)
            throw new InvalidOperationException("Incident not found: " + incidentId);
        if (!incident.isAssigned())
            throw new InvalidOperationException("Incident " + incidentId + " is " + incident.getStatus()
                    + "; a response simulation can only be started for an ASSIGNED (dispatched) incident.");
        ResponseUnit unit = findUnit(incident.getAssignedUnitId());
        if (unit == null)
            throw new InvalidOperationException("The response unit assigned to " + incidentId + " no longer exists.");
        return unit.getId();
    }

    /**
     * Assignment 4: severity (1-5) of an incident, read under the lock. Used by the response
     * task to derive its simulated handling time.
     */
    public synchronized int getIncidentSeverity(String incidentId) throws InvalidOperationException {
        Incident incident = findIncident(incidentId);
        if (incident == null)
            throw new InvalidOperationException("Incident not found: " + incidentId);
        return incident.getSeverity();
    }

    /** Assignment 4: ID of the unit an incident is assigned to (null if none), read under the lock. */
    public synchronized String getAssignedUnitId(String incidentId) throws InvalidOperationException {
        Incident incident = findIncident(incidentId);
        if (incident == null)
            throw new InvalidOperationException("Incident not found: " + incidentId);
        return incident.getAssignedUnitId();
    }

    /** Assignment 4: {available units, busy units, OPEN incidents} read as ONE consistent snapshot. */
    public synchronized int[] getStatusCounts() {
        int available = getAvailableUnits().size();
        return new int[] { available, getUnitCount() - available, getIncidentsByStatus(Incident.OPEN).size() };
    }

    /** Assignment 4: one line "I01 -> RESOLVED, U01 -> available, completed incidents 1", read under the lock. */
    public synchronized String getResponseStateLine(String incidentId, String unitId) {
        Incident incident = findIncident(incidentId);
        ResponseUnit unit = findUnit(unitId);
        String incidentText = incident == null ? incidentId + " -> (removed)" : incidentId + " -> " + incident.getStatus();
        String unitText = unit == null ? unitId + " -> (removed)"
                : unitId + " -> " + (unit.isAvailable() ? "available" : "unavailable")
                  + ", completed incidents " + unit.getCompletedIncidents();
        return incidentText + ", " + unitText;
    }

    /* ======================= resolution ======================= */

    public synchronized void resolveIncident(String incidentId)
            throws InvalidOperationException, InsufficientResourceException {

        Incident incident = findIncident(incidentId);
        if (incident == null)
            throw new InvalidOperationException("Incident not found: " + incidentId);
        if (!incident.isAssigned())
            throw new InvalidOperationException("Incident " + incidentId
                    + " is " + incident.getStatus() + "; only ASSIGNED incidents can be resolved.");

        ResponseUnit unit = findUnit(incident.getAssignedUnitId());
        if (unit == null)
            throw new InvalidOperationException("The assigned response unit no longer exists.");

        // All-or-nothing: remember the unit's state, so that a failure in any of the three
        // resource-consuming steps below (e.g. not enough fuel for the return leg) cannot leave
        // the model half-updated while the lock is released (Assignment 4 consistency rule).
        double[] resourcesBefore = unit.snapshotResources();
        double distanceBefore = unit.getTotalDistanceTravelled();
        int completedBefore = unit.getCompletedIncidents();
        try {
            unit.performIncidentWork(incident);
            unit.move(incident.getDistanceFromBase());
            unit.completeReturn(incident);
        } catch (RuntimeException e) {
            unit.restoreResources(resourcesBefore);
            unit.restoreBaseState(distanceBefore, false, incidentId, completedBefore);
            throw e;
        }

        // 4. Update both objects (nothing below can fail).
        unit.releaseIncident();
        unit.incrementCompletedIncidents();
        incident.resolve();

        System.out.println("Incident " + incidentId + " resolved by unit " + unit.getId() + ".");
    }

    /* ======================= resource management ======================= */

    public synchronized void refuelAll(double amount) throws InvalidOperationException {
        if (amount <= 0) throw new InvalidOperationException("Refuel amount must be positive.");
        int n = 0;
        for (ResponseUnit unit : units.values())
            if (unit instanceof FuelPowered) { ((FuelPowered) unit).refuel(amount); n++; }
        System.out.println(n + " fuel-powered unit(s) refuelled (capped at capacity).");
    }

    public synchronized void rechargeAll(double amount) throws InvalidOperationException {
        if (amount <= 0) throw new InvalidOperationException("Recharge amount must be positive.");
        int n = 0;
        for (ResponseUnit unit : units.values())
            if (unit instanceof BatteryPowered) { ((BatteryPowered) unit).recharge(amount); n++; }
        System.out.println(n + " battery-powered unit(s) recharged (capped at capacity).");
    }

    public synchronized void refillAllWater(double amount) throws InvalidOperationException {
        if (amount <= 0) throw new InvalidOperationException("Water refill amount must be positive.");
        int n = 0;
        for (ResponseUnit unit : units.values())
            if (unit instanceof WaterCarrier) { ((WaterCarrier) unit).refillWater(amount); n++; }
        System.out.println(n + " water carrier(s) refilled (capped at capacity).");
    }

    public synchronized void restockAllSupplies(int amount) throws InvalidOperationException {
        if (amount <= 0) throw new InvalidOperationException("Supply amount must be positive.");
        int n = 0;
        for (ResponseUnit unit : units.values())
            if (unit instanceof SupplyCarrier) { ((SupplyCarrier) unit).loadSupplies(amount); n++; }
        System.out.println(n + " supply carrier(s) restocked (capped at capacity).");
    }

    /* ======================= listing =======================
     *
     * Every listing is built as text by a getXxxListing() method, so the console menu and the
     * GUI can both show exactly the same information. The displayXxx() / listXxx() methods
     * simply print that text.
     */

    private static final Comparator<ResponseUnit> UNIT_ID_ORDER = new Comparator<ResponseUnit>() {
        @Override
        public int compare(ResponseUnit a, ResponseUnit b) { return a.getId().compareTo(b.getId()); }
    };

    private static final Comparator<Incident> INCIDENT_ID_ORDER = new Comparator<Incident>() {
        @Override
        public int compare(Incident a, Incident b) { return a.getId().compareTo(b.getId()); }
    };

    public synchronized String getUnitsListing() {
        return formatUnits(unitsInIdOrder(), "No response units registered.");
    }

    public synchronized String getIncidentsListing() {
        return formatIncidents(incidentsInIdOrder(), "No incidents registered.");
    }

    public synchronized String getAvailableUnitsListing() {
        ArrayList<ResponseUnit> available = getAvailableUnits();
        Collections.sort(available, UNIT_ID_ORDER);
        return formatUnits(available, "No response units are currently available.");
    }

    public synchronized String getIncidentsByStatusListing(String status) throws InvalidOperationException {
        ArrayList<Incident> matching = getIncidentsByStatus(status);
        Collections.sort(matching, INCIDENT_ID_ORDER);
        return formatIncidents(matching, "No incidents with status " + status.trim().toUpperCase() + ".");
    }

    public synchronized String getUnitsSortedByDistanceListing() {
        return "\nResponse units by distance travelled (highest first, ties by ID):\n"
                + formatUnits(getUnitsSortedByDistance(), "No response units registered.");
    }

    public synchronized String getIncidentsSortedByPriorityListing() {
        return "\nIncidents by priority (highest first, then nearest, then ID):\n"
                + formatIncidents(getIncidentsSortedByPriority(), "No incidents registered.");
    }

    public synchronized String getDistinctCapabilitiesListing() {
        HashSet<String> capabilities = getDistinctCapabilities();
        StringBuilder sb = new StringBuilder();
        sb.append("\nDistinct response-unit capabilities (").append(capabilities.size()).append("):\n");
        if (capabilities.isEmpty()) {
            sb.append("(none - no response units registered)\n");
            return sb.toString();
        }
        // A HashSet has no meaningful order, so a temporary sorted list is used for display.
        ArrayList<String> names = new ArrayList<String>(capabilities);
        Collections.sort(names);
        for (String name : names) sb.append("  ").append(name).append('\n');
        return sb.toString();
    }

    public void listUnits()                     { System.out.print(getUnitsListing()); }
    public void listIncidents()                 { System.out.print(getIncidentsListing()); }
    public void displayAvailableUnits()         { System.out.print(getAvailableUnitsListing()); }
    public void displayIncidentsByStatus(String status) throws InvalidOperationException {
        System.out.print(getIncidentsByStatusListing(status));
    }
    public void displayUnitsSortedByDistance()  { System.out.print(getUnitsSortedByDistanceListing()); }
    public void displayIncidentsSortedByPriority() { System.out.print(getIncidentsSortedByPriorityListing()); }
    public void displayDistinctCapabilities()   { System.out.print(getDistinctCapabilitiesListing()); }

    private String formatUnits(ArrayList<ResponseUnit> list, String emptyMessage) {
        if (list.isEmpty()) return emptyMessage + "\n";
        StringBuilder sb = new StringBuilder();
        int position = 0;
        for (ResponseUnit unit : list) {
            sb.append("\n--- [").append(position++).append("] -------------------------\n");
            sb.append(unit.displayInfo()).append('\n');
        }
        return sb.toString();
    }

    private String formatIncidents(ArrayList<Incident> list, String emptyMessage) {
        if (list.isEmpty()) return emptyMessage + "\n";
        StringBuilder sb = new StringBuilder();
        int position = 0;
        for (Incident incident : list) {
            sb.append("\n--- [").append(position++).append("] -------------------------\n");
            sb.append(incident.displayInfo()).append('\n');
        }
        return sb.toString();
    }

    /* ======================= reporting ======================= */

    /** True when at least one available unit can handle the incident and has the resources. */
    private boolean isServiceable(Incident incident) {
        for (ResponseUnit u : units.values()) {
            if (u.isAvailable() && u.canHandle(incident) && u.hasResourcesFor(incident)) return true;
        }
        return false;
    }

    /** Explains why an OPEN incident cannot currently be serviced. */
    private String unserviceableReason(Incident incident) {
        boolean capableUnitExists = false;
        for (ResponseUnit u : units.values())
            if (u.canHandle(incident)) { capableUnitExists = true; break; }
        if (!capableUnitExists) return "No unit with the required capability";

        for (ResponseUnit u : units.values())
            if (u.isAvailable() && u.canHandle(incident))
                return "Insufficient resources";
        return "No suitable available unit";
    }

    /**
     * Every figure is calculated from the collections at the moment the report is requested.
     * No permanent counters exist for reporting.
     */
    public synchronized String generateReport() {
        ArrayList<ResponseUnit> availableUnits = getAvailableUnits();
        ArrayList<Incident> openIncidents = getIncidentsByStatus(Incident.OPEN);
        ArrayList<Incident> assignedIncidents = getIncidentsByStatus(Incident.ASSIGNED);
        ArrayList<Incident> resolvedIncidents = getIncidentsByStatus(Incident.RESOLVED);

        int available = availableUnits.size();
        int busy = units.size() - available;

        double totalDistance = 0.0;
        int totalCompleted = 0;
        ResponseUnit topUnit = null;
        ResponseUnit furthestUnit = null;
        Comparator<ResponseUnit> byDistance = new UnitDistanceComparator();

        for (ResponseUnit u : units.values()) {
            totalDistance += u.getTotalDistanceTravelled();
            totalCompleted += u.getCompletedIncidents();
            if (topUnit == null
                    || u.getCompletedIncidents() > topUnit.getCompletedIncidents()
                    || (u.getCompletedIncidents() == topUnit.getCompletedIncidents()
                        && u.getId().compareTo(topUnit.getId()) < 0)) {
                topUnit = u;
            }
            // The comparator puts the furthest-travelled unit first, so "smaller" means "better".
            if (furthestUnit == null || byDistance.compare(u, furthestUnit) < 0) {
                furthestUnit = u;
            }
        }

        Incident highestPriorityOpen = null;
        Comparator<Incident> byPriority = new IncidentPriorityComparator();
        int unserviceable = 0;
        for (Incident in : openIncidents) {
            if (highestPriorityOpen == null || byPriority.compare(in, highestPriorityOpen) < 0) {
                highestPriorityOpen = in;
            }
            if (!isServiceable(in)) unserviceable++;
        }

        int unresolvedHighSeverity = 0;
        for (Incident in : incidents.values()) {
            if (!in.isResolved() && in.getSeverity() >= 4) unresolvedHighSeverity++;
        }

        ArrayList<String> capabilityNames = new ArrayList<String>(getDistinctCapabilities());
        Collections.sort(capabilityNames);

        StringBuilder sb = new StringBuilder();
        sb.append("\n==================== SYSTEM REPORT ====================\n");
        sb.append("Total response units              : ").append(units.size()).append('\n');
        sb.append("Available response units          : ").append(available).append('\n');
        sb.append("Busy response units               : ").append(busy).append('\n');
        sb.append("Total distance travelled          : ").append(totalDistance).append(" km\n");
        sb.append("Total incidents completed         : ").append(totalCompleted).append('\n');
        sb.append('\n');
        sb.append("Total incidents                   : ").append(incidents.size()).append('\n');
        sb.append("Open incidents                    : ").append(openIncidents.size()).append('\n');
        sb.append("Assigned incidents                : ").append(assignedIncidents.size()).append('\n');
        sb.append("Resolved incidents                : ").append(resolvedIncidents.size()).append('\n');
        sb.append("Unresolved severity 4/5 incidents : ").append(unresolvedHighSeverity).append('\n');
        sb.append("Currently unserviceable incidents : ").append(unserviceable).append('\n');
        sb.append('\n');
        sb.append("Distinct response-unit capabilities: ").append(capabilityNames.size())
          .append(" ").append(capabilityNames).append('\n');
        sb.append('\n');
        sb.append("Highest-priority OPEN incident    : ")
          .append(highestPriorityOpen == null ? "None"
                : highestPriorityOpen.getId() + " (weight "
                    + highestPriorityOpen.getPriorityWeight() + ")").append('\n');
        sb.append("Response unit with the greatest distance travelled: ")
          .append(furthestUnit == null ? "None"
                : furthestUnit.getId() + " (" + furthestUnit.getTotalDistanceTravelled() + " km)").append('\n');
        sb.append("Most completed incidents          : ")
          .append(topUnit == null ? "None"
                  : topUnit.getId() + " (" + topUnit.getCompletedIncidents() + ")").append('\n');
        sb.append("=======================================================\n");
        return sb.toString();
    }

    public synchronized String getUnserviceableIncidentsListing() {
        StringBuilder sb = new StringBuilder();
        sb.append("\nCurrently Unserviceable Incidents\n");
        sb.append("---------------------------------\n");
        boolean found = false;
        for (Incident in : incidentsInIdOrder()) {
            if (!in.isOpen()) continue;
            if (isServiceable(in)) continue;
            found = true;
            sb.append(in.getId()).append(' ').append(in.getRequiredCapability()).append(' ')
              .append(unserviceableReason(in)).append('\n');
        }
        if (!found) sb.append("Every currently OPEN incident is serviceable.\n");
        return sb.toString();
    }

    public void displayUnserviceableIncidents() {
        System.out.print(getUnserviceableIncidentsListing());
    }

    /* ======================= persistence =======================
     *
     * Two pipe-delimited text files are written (same format as Assignment 1):
     *
     *   <prefix>_units.csv
     *     TYPE|id|name|maxSpeed|trafficFactor|totalDistance|available|assignedIncidentId|
     *     completedIncidents|fuel|battery|water|supplies|patients
     *
     *   <prefix>_incidents.csv
     *     TYPE|id|description|distance|severity|status|assignedUnitId|extra1|extra2
     *
     * A value of -1 in a resource column means "this unit does not have that resource".
     * Text fields are escaped (\| \\ \n) so a pipe inside a name can never corrupt a record.
     *
     * Every record carries ALL the information needed to rebuild its object on its own,
     * and the loader puts each record into a HashMap by its ID. The file therefore does not
     * depend on the order of the records - and a HashMap does not promise any order anyway.
     * (Records are written in ID order only so the files are easy to read and compare.)
     */

    public String saveState(String prefix) throws InvalidOperationException {
        if (prefix == null || prefix.trim().isEmpty())
            throw new InvalidOperationException("File prefix cannot be empty.");

        String unitFile = prefix + "_units.csv";
        String incidentFile = prefix + "_incidents.csv";

        // The text of BOTH files is built in one short synchronized block (one consistent
        // snapshot of the shared maps); the slow file I/O happens afterwards, outside the lock,
        // so saving never makes a response thread or the GUI wait for the disk.
        StringWriter unitText = new StringWriter();
        StringWriter incidentText = new StringWriter();
        synchronized (this) {
        try (PrintWriter out = new PrintWriter(unitText)) {
            for (ResponseUnit u : unitsInIdOrder()) {
                double traffic  = (u instanceof GroundResponseUnit) ? ((GroundResponseUnit) u).getTrafficFactor() : -1;
                double fuel     = (u instanceof FuelPowered)    ? ((FuelPowered) u).getFuelLevel()       : -1;
                double battery  = (u instanceof BatteryPowered)  ? ((BatteryPowered) u).getBatteryLevel() : -1;
                double water    = (u instanceof WaterCarrier)    ? ((WaterCarrier) u).getWaterLevel()     : -1;
                int supplies    = (u instanceof SupplyCarrier)   ? ((SupplyCarrier) u).getSupplyLevel()   : -1;
                int patients    = (u instanceof PatientCarrier)  ? ((PatientCarrier) u).getCurrentPatients() : -1;

                out.println(String.join("|",
                        u.getType(), esc(u.getId()), esc(u.getName()),
                        num(u.getMaxSpeed()), num(traffic), num(u.getTotalDistanceTravelled()),
                        Boolean.toString(u.isAvailable()), esc(u.getAssignedIncidentId()),
                        Integer.toString(u.getCompletedIncidents()),
                        num(fuel), num(battery), num(water),
                        Integer.toString(supplies), Integer.toString(patients)));
            }
        }

        try (PrintWriter out = new PrintWriter(incidentText)) {
            for (Incident in : incidentsInIdOrder()) {
                String e1 = "", e2 = "";
                if (in instanceof MedicalIncident) {
                    MedicalIncident x = (MedicalIncident) in;
                    e1 = Integer.toString(x.getPatientCount());
                    e2 = Integer.toString(x.getCriticalPatients());
                } else if (in instanceof FireIncident) {
                    FireIncident x = (FireIncident) in;
                    e1 = num(x.getAffectedArea());
                    e2 = Boolean.toString(x.hasHazardousMaterial());
                } else if (in instanceof InfrastructureIncident) {
                    InfrastructureIncident x = (InfrastructureIncident) in;
                    e1 = Integer.toString(x.getAffectedUsers());
                    e2 = Boolean.toString(x.isCriticalService());
                } else if (in instanceof SearchIncident) {
                    SearchIncident x = (SearchIncident) in;
                    e1 = Integer.toString(x.getMissingPersons());
                    e2 = num(x.getSearchArea());
                } else if (in instanceof SecurityIncident) {
                    SecurityIncident x = (SecurityIncident) in;
                    e1 = Integer.toString(x.getThreatLevel());
                    e2 = Integer.toString(x.getPeopleAtRisk());
                }
                out.println(String.join("|",
                        in.getType(), esc(in.getId()), esc(in.getDescription()),
                        num(in.getDistanceFromBase()), Integer.toString(in.getSeverity()),
                        in.getStatus(), esc(in.getAssignedUnitId()), e1, e2));
            }
        }
        }   // end of synchronized snapshot

        writeFile(unitFile, unitText.toString(), "unit");
        writeFile(incidentFile, incidentText.toString(), "incident");

        String message = "State saved to " + unitFile + " and " + incidentFile + ".";
        System.out.println(message);
        return message;
    }

    /** Writes already-built text to a file. Touches no shared model state, so it needs no lock. */
    private static void writeFile(String fileName, String text, String what) throws InvalidOperationException {
        try (PrintWriter out = new PrintWriter(new FileWriter(fileName))) {
            out.print(text);
            if (out.checkError())
                throw new IOException("write failed");
        } catch (IOException e) {
            throw new InvalidOperationException("Could not save " + what + " state: " + e.getMessage());
        }
    }

    /**
     * Loads a saved state. Both files are parsed into temporary HashMaps first, so a
     * failure while reading (for example a missing file) never destroys the state already in
     * memory. A bad record is reported and skipped; the rest of the file is still loaded.
     * When both files have been read, every assignment link is cross-checked: a unit that
     * points at a missing incident, or at an incident that does not point back, or at an
     * incident that is OPEN or RESOLVED, is reported and released (made AVAILABLE); an
     * ASSIGNED incident whose unit is missing is reported and reset to OPEN.
     */
    public String loadState(String prefix) throws InvalidOperationException {
        if (prefix == null || prefix.trim().isEmpty())
            throw new InvalidOperationException("File prefix cannot be empty.");

        String unitFile = prefix + "_units.csv";
        String incidentFile = prefix + "_incidents.csv";

        HashMap<String, ResponseUnit> loadedUnits = new HashMap<String, ResponseUnit>();
        HashMap<String, Incident> loadedIncidents = new HashMap<String, Incident>();
        int skipped = 0;
        StringBuilder warnings = new StringBuilder();

        try (BufferedReader in = new BufferedReader(new FileReader(unitFile))) {
            String line;
            int lineNo = 0;
            while ((line = in.readLine()) != null) {
                lineNo++;
                if (line.trim().isEmpty()) continue;
                try {
                    ResponseUnit u = parseUnit(line);
                    if (loadedUnits.containsKey(u.getId()))
                        throw new DuplicateIdException("duplicate unit ID " + u.getId());
                    loadedUnits.put(u.getId(), u);
                } catch (RuntimeException e) {
                    skipped++;
                    String warning = "Skipping malformed unit record on line " + lineNo + ": " + e.getMessage();
                    warnings.append(warning).append('\n');
                    System.out.println(warning);
                }
            }
        } catch (IOException e) {
            throw new InvalidOperationException("Could not read " + unitFile + ": " + readErrorReason(e, unitFile));
        }

        try (BufferedReader in = new BufferedReader(new FileReader(incidentFile))) {
            String line;
            int lineNo = 0;
            while ((line = in.readLine()) != null) {
                lineNo++;
                if (line.trim().isEmpty()) continue;
                try {
                    Incident inc = parseIncident(line);
                    if (loadedIncidents.containsKey(inc.getId()))
                        throw new DuplicateIdException("duplicate incident ID " + inc.getId());
                    loadedIncidents.put(inc.getId(), inc);
                } catch (RuntimeException e) {
                    skipped++;
                    String warning = "Skipping malformed incident record on line " + lineNo + ": " + e.getMessage();
                    warnings.append(warning).append('\n');
                    System.out.println(warning);
                }
            }
        } catch (IOException e) {
            throw new InvalidOperationException("Could not read " + incidentFile + ": " + readErrorReason(e, incidentFile));
        }

        //  Every broken link is reported and repaired
        // before the state is used, so the dispatch logic never sees a half-assignment.
        StringBuilder linkWarnings = new StringBuilder();
        int repaired = 0;

        for (ResponseUnit u : new ArrayList<ResponseUnit>(loadedUnits.values())) {
            String incidentId = u.getAssignedIncidentId();
            if (incidentId == null) continue;                     // a free unit needs no check
            Incident linked = loadedIncidents.get(incidentId);
            String reason;
            if (linked == null) {
                reason = "that incident is not in " + incidentFile;
            } else if (!u.getId().equals(linked.getAssignedUnitId())) {
                reason = "the incident records "
                        + (linked.getAssignedUnitId() == null ? "no unit" : "unit " + linked.getAssignedUnitId());
            } else if (linked.isOpen()) {
                reason = "the incident is OPEN, so it cannot keep a unit busy";
            } else if (linked.isResolved()) {
                reason = "the incident is RESOLVED, so its unit must be free again";
            } else {
                continue;                                         // ASSIGNED and matching: consistent, stays busy
            }
            linkWarnings.append("Unit ").append(u.getId()).append(" was linked to incident ")
                    .append(incidentId).append(" but ").append(reason)
                    .append(" - unit marked AVAILABLE.").append('\n');
            u.releaseIncident();
            repaired++;
        }

        for (Incident inc : new ArrayList<Incident>(loadedIncidents.values())) {
            String unitId = inc.getAssignedUnitId();
            if (unitId == null) continue;                         // an OPEN incident has no unit
            ResponseUnit linked = loadedUnits.get(unitId);
            if (linked == null) {
                if (inc.isAssigned()) {
                    linkWarnings.append("Incident ").append(inc.getId()).append(" was ASSIGNED to unit ")
                            .append(unitId).append(" which is not in ").append(unitFile)
                            .append(" - incident reset to OPEN.").append('\n');
                    inc.restoreState(Incident.OPEN, null);
                    repaired++;
                } else {
                    linkWarnings.append("Incident ").append(inc.getId()).append(" records unit ")
                            .append(unitId).append(" which is not in ").append(unitFile)
                            .append(" (kept as the history of the RESOLVED incident).").append('\n');
                }
                continue;
            }
            if (inc.isAssigned() && !inc.getId().equals(linked.getAssignedIncidentId())) {
                linkWarnings.append("Incident ").append(inc.getId()).append(" was ASSIGNED to unit ")
                        .append(unitId).append(" which is not assigned to it - incident reset to OPEN.").append('\n');
                inc.restoreState(Incident.OPEN, null);
                repaired++;
            }
        }

        for (String warning : linkWarnings.toString().split("\n")) {
            if (!warning.isEmpty()) System.out.println(warning);
        }
        warnings.append(linkWarnings);

        // Commit: reading and parsing above touched only local maps, so no lock was needed.
        // The previously active state is replaced now, in one short synchronized block.
        synchronized (this) {
            this.units.clear();
            this.units.putAll(loadedUnits);
            this.incidents.clear();
            this.incidents.putAll(loadedIncidents);
        }

        String message = "Loaded " + loadedUnits.size() + " response unit(s) and " + loadedIncidents.size()
                + " incident(s)" + (skipped > 0 ? " (" + skipped + " malformed record(s) skipped)" : "")
                + (repaired > 0 ? " (" + repaired + " inconsistent assignment(s) repaired)" : "") + ".";
        System.out.println(message);
        return warnings + message;
    }

    /**
     * Reconstructs a unit from its saved representation. A switch on the stored type tag
     * is legitimate here: the program is building an object from an external
     * representation, not deciding runtime behaviour.
     */
    private ResponseUnit parseUnit(String line) {
        String[] p = line.split("\\|", -1);
        if (p.length != 14)
            throw new InvalidOperationException("expected 14 fields, found " + p.length);

        String type     = p[0].trim();
        String id       = unesc(p[1]);
        String name     = unesc(p[2]);
        double speed    = parseDouble(p[3], "maxSpeed");
        double traffic  = parseDouble(p[4], "trafficFactor");
        double distance = parseDouble(p[5], "totalDistance");
        boolean available = parseBoolean(p[6]);
        String assigned = unesc(p[7]);
        int completed   = parseInt(p[8], "completedIncidents");
        double fuel     = parseDouble(p[9], "fuel");
        double battery  = parseDouble(p[10], "battery");
        double water    = parseDouble(p[11], "water");
        int supplies    = parseInt(p[12], "supplies");
        int patients    = parseInt(p[13], "patients");

        ResponseUnit u;
        switch (type) {
            case "AMBULANCE":
                u = new Ambulance(id, name, speed, traffic, fuel, patients);
                ((Ambulance) u).restoreResourceState(fuel, patients);
                break;
            case "FIRE_ENGINE":
                u = new FireEngine(id, name, speed, traffic, fuel, water);
                ((FireEngine) u).restoreResourceState(fuel, water);
                break;
            case "REPAIR_VAN":
                u = new RepairVan(id, name, speed, traffic, fuel, supplies);
                ((RepairVan) u).restoreResourceState(fuel, supplies);
                break;
            case "SEARCH_DRONE":
                u = new SearchDrone(id, name, speed, battery);
                ((SearchDrone) u).restoreResourceState(battery);
                break;
            case "SECURITY_RESPONSE":
                u = new SecurityResponseUnit(id, name, speed, traffic, fuel, supplies);
                ((SecurityResponseUnit) u).restoreResourceState(fuel, supplies);
                break;
            case "GROUND_UNIT":
                u = new GroundResponseUnit(id, name, speed, traffic);
                break;
            case "RESPONSE_UNIT":
                u = new ResponseUnit(id, name, speed);
                break;
            default:
                throw new InvalidOperationException("unknown unit type '" + type + "'");
        }

        u.restoreBaseState(distance, available, assigned, completed);
        return u;
    }

    private Incident parseIncident(String line) {
        String[] p = line.split("\\|", -1);
        if (p.length != 9)
            throw new InvalidOperationException("expected 9 fields, found " + p.length);

        String type = p[0].trim();
        String id = unesc(p[1]);
        String description = unesc(p[2]);
        double distance = parseDouble(p[3], "distance");
        int severity = parseInt(p[4], "severity");
        String status = p[5].trim();
        String assigned = unesc(p[6]);

        Incident in;
        switch (type) {
            case "MEDICAL":
                in = new MedicalIncident(id, description, distance, severity,
                        parseInt(p[7], "patientCount"), parseInt(p[8], "criticalPatients"));
                break;
            case "FIRE":
                in = new FireIncident(id, description, distance, severity,
                        parseDouble(p[7], "affectedArea"), parseBoolean(p[8]));
                break;
            case "INFRASTRUCTURE":
                in = new InfrastructureIncident(id, description, distance, severity,
                        parseInt(p[7], "affectedUsers"), parseBoolean(p[8]));
                break;
            case "SEARCH":
                in = new SearchIncident(id, description, distance, severity,
                        parseInt(p[7], "missingPersons"), parseDouble(p[8], "searchArea"));
                break;
            case "SECURITY":
                in = new SecurityIncident(id, description, distance, severity,
                        parseInt(p[7], "threatLevel"), parseInt(p[8], "peopleAtRisk"));
                break;
            case "GENERAL":
                in = new Incident(id, description, distance, severity);
                break;
            default:
                throw new InvalidOperationException("unknown incident type '" + type + "'");
        }

        in.restoreState(status, assigned);
        return in;
    }

    /* ---------------- small parsing / formatting helpers ---------------- */

    /**
     * The reason part of a read error. FileNotFoundException already repeats the file name
     * ("sample_units.csv (No such file or directory)"), so the name is removed here and the
     * caller adds it once: "Could not read sample_units.csv: No such file or directory".
     */
    private static String readErrorReason(IOException e, String fileName) {
        String message = e.getMessage();
        if (message == null) return e.getClass().getSimpleName();
        String reason = message.replace(fileName, "").replace(new File(fileName).getAbsolutePath(), "");
        reason = reason.trim().replaceAll("^[:,\\-]+", "").trim();
        if (reason.startsWith("(") && reason.endsWith(")")) reason = reason.substring(1, reason.length() - 1).trim();
        return reason.isEmpty() ? e.getClass().getSimpleName() : reason;
    }

    private static String num(double x) { return Double.toString(x); }

    private static double parseDouble(String s, String field) {
        try {
            double value = Double.parseDouble(s.trim());
            if (Double.isNaN(value) || Double.isInfinite(value))
                throw new InvalidOperationException("field '" + field + "' is not a finite number: '" + s + "'");
            return value;
        }
        catch (NumberFormatException e) {
            throw new InvalidOperationException("field '" + field + "' is not a number: '" + s + "'");
        }
    }

    private static int parseInt(String s, String field) {
        try { return Integer.parseInt(s.trim()); }
        catch (NumberFormatException e) {
            throw new InvalidOperationException("field '" + field + "' is not an integer: '" + s + "'");
        }
    }

    private static boolean parseBoolean(String s) {
        String t = s.trim();
        if ("true".equalsIgnoreCase(t)) return true;
        if ("false".equalsIgnoreCase(t)) return false;
        throw new InvalidOperationException("expected true or false, found '" + s + "'");
    }

    private static String esc(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\') sb.append("\\\\");
            else if (c == '|') sb.append("\\p");
            else if (c == '\n') sb.append("\\n");
            else sb.append(c);
        }
        return sb.toString();
    }

    private static String unesc(String s) {
        if (s == null || s.isEmpty()) return null;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char n = s.charAt(++i);
                if (n == 'p') sb.append('|');
                else if (n == 'n') sb.append('\n');
                else sb.append(n);
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
