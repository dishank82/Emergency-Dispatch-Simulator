package incidents;

import exceptions.InvalidOperationException;

public class FireIncident extends Incident {
    private double affectedArea;
    private boolean hazardousMaterial;

     public FireIncident(String id, String description, double distance, int severity,
                        double affectedArea, boolean hazardousMaterial) throws InvalidOperationException {
        super(id, description, distance, severity);
        if (affectedArea < 0) throw new InvalidOperationException("Affected area cannot be negative.");
        this.affectedArea = affectedArea;
        this.hazardousMaterial = hazardousMaterial;


    }

    public double getAffectedArea() { return affectedArea; }
    public boolean hasHazardousMaterial() { return hazardousMaterial; }

    @Override
    public String getType() { return "FIRE"; }
    
    @Override 
    public String getRequiredCapability() { return "FIRE"; }

    @Override
    public double getPriorityWeight(){
        double PriorityWeight = 7.0 * getSeverity();

        if (hazardousMaterial) {
            PriorityWeight += 15.0;
        }
        return PriorityWeight;
    }

    @Override
    public double getWorkload() { return 300.0 * getSeverity() + 0.2 * affectedArea; }

    @Override 
    public String displayInfo() {
        return super.displayInfo() + "\nAffected Area: " + affectedArea +
               " sq.m\nHazardous Material: " + hazardousMaterial;
    }

    

}