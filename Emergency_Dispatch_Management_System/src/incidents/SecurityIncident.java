package incidents;

import exceptions.InvalidOperationException;

/**
 * A security incident: an armed threat, a riot, a hostile intrusion, a bomb threat, and
 * similar events requiring the area to be secured and people to be protected.
 * Required capability: SECURITY.
 */
public class SecurityIncident extends Incident {

    private int threatLevel;   // 1 (low) .. 5 (extreme)
    private int peopleAtRisk;

    public SecurityIncident(String id, String description, double distance, int severity,
                            int threatLevel, int peopleAtRisk) throws InvalidOperationException {
        super(id, description, distance, severity);
        if (threatLevel < 1 || threatLevel > 5)
            throw new InvalidOperationException("Threat level must be between 1 and 5.");
        if (peopleAtRisk < 0)
            throw new InvalidOperationException("People at risk cannot be negative.");
        this.threatLevel = threatLevel;
        this.peopleAtRisk = peopleAtRisk;
    }

    public int getThreatLevel() { return threatLevel; }
    public int getPeopleAtRisk() { return peopleAtRisk; }

    @Override public String getType() { return "SECURITY"; }
    @Override public String getRequiredCapability() { return "SECURITY"; }

    /**
     * Security incidents outrank ordinary incidents of the same severity, because a live
     * threat escalates quickly:
     *   8 * severity + 4 * threatLevel + min(peopleAtRisk / 10, 10).
     */
    @Override
    public double getPriorityWeight() {
        return 8.0 * getSeverity() + 4.0 * threatLevel + Math.min(peopleAtRisk / 10.0, 10.0);
    }

    /** Equipment kits required: 2 * threatLevel + ceil(peopleAtRisk / 10). */
    @Override
    public double getWorkload() {
        return 2.0 * threatLevel + Math.ceil(peopleAtRisk / 10.0);
    }

    @Override
    public String displayInfo() {
        return super.displayInfo() + "\nThreat Level: " + threatLevel +
               "\nPeople at Risk: " + peopleAtRisk;
    }
}
