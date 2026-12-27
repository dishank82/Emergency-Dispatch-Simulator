package incidents;

import exceptions.InvalidOperationException;

/**
 * An infrastructure failure: power, water supply, communications, damaged roads, etc.
 * Required capability: REPAIR.
 */
public class InfrastructureIncident extends Incident {

    public static final double CRITICAL_SERVICE_PENALTY = 10.0;
    public static final double MAX_USER_COMPONENT = 10.0;

    private int affectedUsers;
    private boolean criticalService;

    public InfrastructureIncident(String id, String description, double distance, int severity,
                                  int affectedUsers, boolean criticalService)
            throws InvalidOperationException {
        super(id, description, distance, severity);
        if (affectedUsers < 0)
            throw new InvalidOperationException("Affected users cannot be negative.");
        this.affectedUsers = affectedUsers;
        this.criticalService = criticalService;
    }

    public int getAffectedUsers() { return affectedUsers; }
    public boolean isCriticalService() { return criticalService; }

    @Override public String getType() { return "INFRASTRUCTURE"; }
    @Override public String getRequiredCapability() { return "REPAIR"; }

    
    @Override
    public double getPriorityWeight() {
        double weight = 5.0 * getSeverity();
        if (criticalService) weight += CRITICAL_SERVICE_PENALTY;
        weight += Math.min(affectedUsers / 100.0, MAX_USER_COMPONENT);
        return weight;
    }

    /** Required supply units: ceil(severity + affectedUsers / 500.0). */
    @Override
    public double getWorkload() {
        return Math.ceil(getSeverity() + affectedUsers / 500.0);
    }

    @Override
    public String displayInfo() {
        return super.displayInfo() + "\nAffected Users: " + affectedUsers +
               "\nCritical Service: " + criticalService;
    }
}
