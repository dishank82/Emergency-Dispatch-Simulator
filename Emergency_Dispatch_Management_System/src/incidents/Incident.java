package incidents;

import exceptions.InvalidOperationException;

/**
 * Root of the incident hierarchy. A normal concrete class: a plain Incident models a
 * generic emergency requiring the GENERAL capability.
 */
public class Incident {

    public static final String OPEN = "OPEN";
    public static final String ASSIGNED = "ASSIGNED";
    public static final String RESOLVED = "RESOLVED";

    private String id;
    private String description;
    private double distanceFromBase;
    private int severity;
    private String status;
    private String assignedUnitId;

    public Incident(String id, String description, double distanceFromBase, int severity)
            throws InvalidOperationException {
        if (id == null || id.trim().isEmpty())
            throw new InvalidOperationException("Incident ID cannot be null or empty.");
        if (description == null || description.trim().isEmpty())
            throw new InvalidOperationException("Description cannot be null or empty.");
        if (distanceFromBase < 0)
            throw new InvalidOperationException("Distance cannot be negative.");
        if (severity < 1 || severity > 5)
            throw new InvalidOperationException("Severity must be between 1 and 5.");
        this.id = id.trim();
        this.description = description.trim();
        this.distanceFromBase = distanceFromBase;
        this.severity = severity;
        this.status = OPEN;
        this.assignedUnitId = null;
    }

    /* ---------------- polymorphic description of the incident ---------------- */

    public String getRequiredCapability() { return "GENERAL"; }
    public double getPriorityWeight() { return severity * 5.0; }
    public double getWorkload() { return severity; }
    public String getType() { return "GENERAL"; }

    /* ---------------- accessors ---------------- */

    public String getId() { return id; }
    public String getDescription() { return description; }
    public double getDistanceFromBase() { return distanceFromBase; }
    public int getSeverity() { return severity; }
    public String getStatus() { return status; }
    public String getAssignedUnitId() { return assignedUnitId; }

    public boolean isOpen() { return OPEN.equals(status); }
    public boolean isAssigned() { return ASSIGNED.equals(status); }
    public boolean isResolved() { return RESOLVED.equals(status); }

    /* ---------------- life-cycle ---------------- */

    public void assignUnit(String unitId) throws InvalidOperationException {
        if (unitId == null || unitId.trim().isEmpty())
            throw new InvalidOperationException("Assigned unit ID cannot be empty.");
        if (isResolved())
            throw new InvalidOperationException("A resolved incident cannot be assigned again.");
        if (!isOpen())
            throw new InvalidOperationException("Only OPEN incidents can be assigned.");
        status = ASSIGNED;
        assignedUnitId = unitId;
    }

    public void resolve() throws InvalidOperationException {
        if (!isAssigned())
            throw new InvalidOperationException("Only ASSIGNED incidents can be resolved.");
        status = RESOLVED;
        // assignedUnitId is deliberately retained so the report shows who handled it.
    }

    /* ---------------- persistence support ---------------- */

    public void restoreState(String status, String assignedUnitId) throws InvalidOperationException {
        if (!OPEN.equals(status) && !ASSIGNED.equals(status) && !RESOLVED.equals(status))
            throw new InvalidOperationException("Invalid incident status: " + status);
        boolean hasUnit = assignedUnitId != null && !assignedUnitId.isEmpty();
        if (OPEN.equals(status) && hasUnit)
            throw new InvalidOperationException("An OPEN incident cannot have an assigned unit.");
        if (ASSIGNED.equals(status) && !hasUnit)
            throw new InvalidOperationException("An ASSIGNED incident must record its unit.");
        this.status = status;
        this.assignedUnitId = hasUnit ? assignedUnitId : null;
    }

    /* ---------------- display ---------------- */

    public String displayInfo() {
        return "Type: " + getType() + "\n" +
               "ID: " + id + "\n" +
               "Description: " + description + "\n" +
               "Distance from Base: " + distanceFromBase + " km\n" +
               "Severity: " + severity + "\n" +
               "Status: " + status + "\n" +
               "Assigned Unit: " + (assignedUnitId == null ? "None" : assignedUnitId) + "\n" +
               "Required Capability: " + getRequiredCapability() + "\n" +
               "Priority Weight: " + getPriorityWeight() + "\n" +
               "Workload: " + getWorkload();
    }

    @Override
    public String toString() { return displayInfo(); }
}
