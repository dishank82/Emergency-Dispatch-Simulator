package units;

import dispatch.DispatchPolicy;
import exceptions.InsufficientResourceException;
import exceptions.InvalidOperationException;
import incidents.Incident;


public class ResponseUnit {

    private String id;
    private String name;
    private double maxSpeed;
    private double totalDistanceTravelled;
    private boolean available;
    private String assignedIncidentId;
    private int completedIncidents;

    public ResponseUnit(String id, String name, double maxSpeed) throws InvalidOperationException {
        if (id == null || id.trim().isEmpty())
            throw new InvalidOperationException("Unit ID cannot be null or empty.");
        if (name == null || name.trim().isEmpty())
            throw new InvalidOperationException("Unit name cannot be null or empty.");
        if (maxSpeed <= 0)
            throw new InvalidOperationException("Maximum speed must be greater than zero.");
        this.id = id.trim();
        this.name = name.trim();
        this.maxSpeed = maxSpeed;
        this.totalDistanceTravelled = 0.0;
        this.available = true;
        this.assignedIncidentId = null;
        this.completedIncidents = 0;
    }

    /* ---------------- accessors ---------------- */

    public String getId() { return id; }
    public String getName() { return name; }
    public double getMaxSpeed() { return maxSpeed; }
    public double getTotalDistanceTravelled() { return totalDistanceTravelled; }
    public boolean isAvailable() { return available; }
    public String getAssignedIncidentId() { return assignedIncidentId; }
    public int getCompletedIncidents() { return completedIncidents; }

   
    public String getType() { return "RESPONSE_UNIT"; }

    /* ---------------- movement ---------------- */

    
    protected void recordDistance(double distance) throws InvalidOperationException {
        if (distance < 0) throw new InvalidOperationException("Distance cannot be negative.");
        totalDistanceTravelled += distance;
    }

    
    public void move(double distance) throws InvalidOperationException, InsufficientResourceException {
        recordDistance(distance);
        System.out.println("Unit " + id + " travelling " + distance + " km.");
    }

    public double estimateArrivalTime(double distance) throws InvalidOperationException {
        if (distance < 0) throw new InvalidOperationException("Distance cannot be negative.");
        return distance / maxSpeed;
    }

    /* ---------------- capability / suitability ---------------- */

    public String getCapability() { return "GENERAL"; }

    /**
     * A unit can handle an incident when the capabilities match.
     * A GENERAL incident may be handled by any response unit.
        */
    public boolean canHandle(Incident incident) {
        if (incident == null) return false;
        String required = incident.getRequiredCapability();
        return "GENERAL".equals(required) || getCapability().equals(required);
    }

    /** Units without consumable resources are always resource-ready. */
    public boolean hasResourcesFor(Incident incident)
            throws InvalidOperationException, InsufficientResourceException {
        return incident != null;
    }

    /**
     * Basic dispatch score: estimated arrival time in minutes minus the incident
     * priority weight. Lower is better. Subclasses add their own penalties.
     */
    public double calculateDispatchScore(Incident incident, DispatchPolicy policy)
            throws InvalidOperationException {
        if (incident == null) throw new InvalidOperationException("Incident cannot be null.");
        if (policy == null) throw new InvalidOperationException("Dispatch policy cannot be null.");
        return estimateArrivalTime(incident.getDistanceFromBase()) * 60.0
                - incident.getPriorityWeight();
    }

    /* ---------------- eligibility check ---------------- */
    public static final String ELIGIBLE = "Eligible";

    public String getRejectionReason(Incident incident, DispatchPolicy policy)
            throws InvalidOperationException, InsufficientResourceException {
        if (!canHandle(incident)) return "Capability mismatch";
        if (!hasResourcesFor(incident)) return "Insufficient resources";
        return ELIGIBLE;
    }

    /* ---------------- assignment life-cycle ---------------- */

    public void assignIncident(String incidentId) throws InvalidOperationException {
        if (incidentId == null || incidentId.trim().isEmpty())
            throw new InvalidOperationException("Incident ID cannot be empty.");
        if (!available)
            throw new InvalidOperationException("Unit " + id + " is already assigned to " + assignedIncidentId + ".");
        available = false;
        assignedIncidentId = incidentId;
    }

    public void releaseIncident() {
        available = true;
        assignedIncidentId = null;
    }

    public void incrementCompletedIncidents() { completedIncidents++; }

    /**
     * Polymorphic hook 1: the work performed at the incident scene.
     * Each concrete unit consumes its own operational resource here.
     */
    public void performIncidentWork(Incident incident)
            throws InvalidOperationException, InsufficientResourceException {
        // A GENERAL unit consumes no operational resource.
    }

    /**
     * Polymorphic hook 2: work performed after the unit has returned to base
     * (for example an ambulance handing its patients over at the hospital).
     */
    public void completeReturn(Incident incident)
            throws InvalidOperationException, InsufficientResourceException {
        // Nothing to do by default.
    }

    

    /**
     * Assignment 4: copy of this unit's operational resources (fuel, water, patients, ...).
     * DispatchManager.resolveIncident() takes one before changing anything so that, if a later
     * step of the resolution fails, the unit can be put back exactly as it was and the model is
     * never left half-updated. A GENERAL unit has no resources.
     */
    public double[] snapshotResources() { return new double[0]; }

    /** Assignment 4: puts back the resources captured by snapshotResources(). */
    public void restoreResources(double[] snapshot) throws InvalidOperationException { }

    /** Used only by the persistence layer to restore saved operational state. */
    public void restoreBaseState(double totalDistance, boolean available,
                                 String assignedIncidentId, int completedIncidents)
            throws InvalidOperationException {
        if (totalDistance < 0 || completedIncidents < 0)
            throw new InvalidOperationException("Invalid saved unit state.");
        if (!available && (assignedIncidentId == null || assignedIncidentId.isEmpty()))
            throw new InvalidOperationException("Busy unit must have an assigned incident.");
        if (available && assignedIncidentId != null && !assignedIncidentId.isEmpty())
            throw new InvalidOperationException("Available unit cannot have an assignment.");
        this.totalDistanceTravelled = totalDistance;
        this.available = available;
        this.assignedIncidentId = (assignedIncidentId == null || assignedIncidentId.isEmpty())
                ? null : assignedIncidentId;
        this.completedIncidents = completedIncidents;
    }

    /* ---------------- display ---------------- */

    public String displayInfo() {
        return "Type: " + getType() + "\n" +
               "ID: " + id + "\n" +
               "Name: " + name + "\n" +
               "Max Speed: " + maxSpeed + " km/h\n" +
               "Capability: " + getCapability() + "\n" +
               "Total Distance: " + totalDistanceTravelled + " km\n" +
               "Status: " + (available ? "AVAILABLE" : "BUSY") + "\n" +
               "Assigned Incident: " + (assignedIncidentId == null ? "None" : assignedIncidentId) + "\n" +
               "Completed Incidents: " + completedIncidents;
    }

    @Override
    public String toString() { return displayInfo(); }
}
