package incidents;

import exceptions.InvalidOperationException;

public class MedicalIncident extends Incident {
     private int patientCount;
    private int criticalPatients;

    public MedicalIncident(String id, String description, double distance, int severity,
                           int patientCount, int criticalPatients) throws InvalidOperationException {
        super(id, description, distance, severity);
        if (patientCount < 0) throw new InvalidOperationException("Patient count cannot be negative.");
        if (criticalPatients < 0 || criticalPatients > patientCount)
            throw new InvalidOperationException("Critical patients must be between 0 and patient count.");
        this.patientCount = patientCount;
        this.criticalPatients = criticalPatients;
    }
    public int getPatientCount() { return patientCount; }
    public int getCriticalPatients() { return criticalPatients; }

    @Override
    public String getType() { return "MEDICAL"; }

    @Override 
    public String getRequiredCapability() { return "MEDICAL"; }

    @Override 
    public double getPriorityWeight() { return 6.0 * getSeverity() + 3.0 * criticalPatients; }

    @Override 
    public double getWorkload() { return patientCount; }
   
    @Override 
    public String displayInfo() {
        return super.displayInfo() + "\nPatients: " + patientCount +
               "\nCritical Patients: " + criticalPatients;
    }
}