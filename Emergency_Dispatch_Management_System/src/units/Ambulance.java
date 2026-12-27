package units;

import capabilities.FuelPowered;
import capabilities.PatientCarrier;
import dispatch.DispatchPolicy;
import exceptions.InsufficientResourceException;
import exceptions.InvalidOperationException;
import incidents.Incident;

/**
 * Ambulance: a ground unit that burns fuel and carries patients.
 * Capability: MEDICAL.
 */
public class Ambulance extends GroundResponseUnit implements FuelPowered, PatientCarrier {

    public static final double FUEL_CAPACITY = 80.0;      // litres
    public static final double FUEL_EFFICIENCY = 12.0;    // km per litre
    public static final int PATIENT_CAPACITY = 4;
    

    private double fuelLevel;
    private int currentPatients;

    public Ambulance(String id, String name, double maxSpeed, double trafficFactor,
                     double fuelLevel, int currentPatients) throws InvalidOperationException {
        super(id, name, maxSpeed, trafficFactor);
        if (fuelLevel < 0 || fuelLevel > FUEL_CAPACITY)
            throw new InvalidOperationException("Fuel level must be between 0 and " + FUEL_CAPACITY + ".");
        if (currentPatients < 0 || currentPatients > PATIENT_CAPACITY)
            throw new InvalidOperationException("Patient count must be between 0 and " + PATIENT_CAPACITY + ".");
        this.fuelLevel = fuelLevel;
        this.currentPatients = currentPatients;
    }

    /* ---------------- FuelPowered ---------------- */

    @Override public double getFuelLevel() { return fuelLevel; }
    @Override public double getFuelCapacity() { return FUEL_CAPACITY; }

    @Override
    public void refuel(double amount) throws InvalidOperationException {
        if (amount <= 0) throw new InvalidOperationException("Refuel amount must be positive.");
        fuelLevel = Math.min(FUEL_CAPACITY, fuelLevel + amount);
    }

    @Override
    public double consumeFuel(double distance)
            throws InvalidOperationException, InsufficientResourceException {
        if (distance < 0) throw new InvalidOperationException("Distance cannot be negative.");
        double required = distance / FUEL_EFFICIENCY;
        if (required > fuelLevel)
            throw new InsufficientResourceException("Ambulance " + getId() + " has insufficient fuel.");
        fuelLevel = Math.max(0.0, fuelLevel - required);
        return required;
    }

    @Override
    public boolean hasFuelFor(double distance) throws InvalidOperationException {
        if (distance < 0) throw new InvalidOperationException("Distance cannot be negative.");
        return distance / FUEL_EFFICIENCY <= fuelLevel;
    }

    /* ---------------- PatientCarrier ---------------- */

    @Override public int getPatientCapacity() { return PATIENT_CAPACITY; }
    @Override public int getCurrentPatients() { return currentPatients; }

    @Override
    public void boardPatients(int number)
            throws InvalidOperationException, InsufficientResourceException {
        if (number < 0) throw new InvalidOperationException("Patient count cannot be negative.");
        if (currentPatients + number > PATIENT_CAPACITY)
            throw new InsufficientResourceException("Ambulance " + getId() + " has insufficient patient capacity.");
        currentPatients += number;
    }

    @Override
    public void releasePatients(int number)
            throws InvalidOperationException, InsufficientResourceException {
        if (number < 0) throw new InvalidOperationException("Patient count cannot be negative.");
        if (number > currentPatients)
            throw new InsufficientResourceException("Cannot release more patients than are on board.");
        currentPatients -= number;
    }

    /* ---------------- capability and suitability ---------------- */

    @Override public String getCapability() { return "MEDICAL"; }
    @Override public String getType() { return "AMBULANCE"; }

    /** Patients required by an incident. MedicalIncident defines workload as its patient count. */
    private int requiredPatients(Incident incident) {
        return (int) Math.ceil(incident.getWorkload());
    }

    @Override
    public boolean hasResourcesFor(Incident incident) throws InvalidOperationException {
        if (!canHandle(incident)) return false;
        return currentPatients + requiredPatients(incident) <= PATIENT_CAPACITY
                && hasFuelFor(2.0 * incident.getDistanceFromBase());
    }

    @Override
    public double calculateDispatchScore(Incident incident, DispatchPolicy policy)
            throws InvalidOperationException {
        double score = super.calculateDispatchScore(incident, policy);
        score += 3.0 * currentPatients;
        if (fuelLevel < policy.getLowFuelThreshold() * FUEL_CAPACITY)
            score += policy.getLowFuelPenalty();
        return score;
    }

    @Override
    public String getRejectionReason(Incident incident, DispatchPolicy policy)
            throws InvalidOperationException {
        if (!canHandle(incident)) return "Capability mismatch";
        if (currentPatients + requiredPatients(incident) > PATIENT_CAPACITY)
            return "Insufficient patient capacity";
        if (!hasFuelFor(2.0 * incident.getDistanceFromBase()))
            return "Insufficient fuel for the round trip";
        return ELIGIBLE;
    }

    /* ---------------- operations ---------------- */

    @Override
    public void move(double distance) throws InvalidOperationException, InsufficientResourceException {
        consumeFuel(distance);
        super.move(distance);
    }

    /** At the scene the ambulance loads the patients. */
    @Override
    public void performIncidentWork(Incident incident)
            throws InvalidOperationException, InsufficientResourceException {
        int patients = requiredPatients(incident);
        boardPatients(patients);
        System.out.println("Ambulance " + getId() + " loaded " + patients + " patient(s).");
    }

    /** Back at base the patients are handed over, so the ambulance is empty again. */
    @Override
    public void completeReturn(Incident incident)
            throws InvalidOperationException, InsufficientResourceException {
        int patients = requiredPatients(incident);
        releasePatients(patients);
        System.out.println("Ambulance " + getId() + " handed over " + patients + " patient(s) at the hospital.");
    }

    /* ---------------- persistence and display ---------------- */

    @Override
    public double[] snapshotResources() { return new double[] { fuelLevel, currentPatients }; }

    @Override
    public void restoreResources(double[] s) throws InvalidOperationException { restoreResourceState(s[0], (int) s[1]); }

    public void restoreResourceState(double fuelLevel, int currentPatients)
            throws InvalidOperationException {
        if (fuelLevel < 0 || fuelLevel > FUEL_CAPACITY
                || currentPatients < 0 || currentPatients > PATIENT_CAPACITY)
            throw new InvalidOperationException("Invalid saved ambulance resource state.");
        this.fuelLevel = fuelLevel;
        this.currentPatients = currentPatients;
    }

    @Override
    public String displayInfo() {
        return super.displayInfo()
                + "\nFuel: " + fuelLevel + "/" + FUEL_CAPACITY + " L"
                + "\nPatients: " + currentPatients + "/" + PATIENT_CAPACITY;
    }
}
