package units;

import capabilities.FuelPowered;
import capabilities.SupplyCarrier;
import dispatch.DispatchPolicy;
import exceptions.InsufficientResourceException;
import exceptions.InvalidOperationException;
import incidents.Incident;
import incidents.SecurityIncident;


public class SecurityResponseUnit extends GroundResponseUnit implements FuelPowered, SupplyCarrier {

    public static final double FUEL_CAPACITY = 120.0;  // litres
    public static final double FUEL_EFFICIENCY = 8.0;  // km per litre
    public static final int SUPPLY_CAPACITY = 20;      // equipment kits
   

    private double fuelLevel;
    private int supplyLevel;

    public SecurityResponseUnit(String id, String name, double maxSpeed, double trafficFactor,
                                double fuelLevel, int supplyLevel) throws InvalidOperationException {
        super(id, name, maxSpeed, trafficFactor);
        if (fuelLevel < 0 || fuelLevel > FUEL_CAPACITY)
            throw new InvalidOperationException("Fuel level must be between 0 and " + FUEL_CAPACITY + ".");
        if (supplyLevel < 0 || supplyLevel > SUPPLY_CAPACITY)
            throw new InvalidOperationException("Equipment level must be between 0 and " + SUPPLY_CAPACITY + ".");
        this.fuelLevel = fuelLevel;
        this.supplyLevel = supplyLevel;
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
            throw new InsufficientResourceException("Security unit " + getId() + " has insufficient fuel.");
        fuelLevel = Math.max(0.0, fuelLevel - required);
        return required;
    }

    @Override
    public boolean hasFuelFor(double distance) throws InvalidOperationException {
        if (distance < 0) throw new InvalidOperationException("Distance cannot be negative.");
        return distance / FUEL_EFFICIENCY <= fuelLevel;
    }

    /* ---------------- SupplyCarrier (security equipment) ---------------- */

    @Override public int getSupplyLevel() { return supplyLevel; }
    @Override public int getSupplyCapacity() { return SUPPLY_CAPACITY; }

    @Override
    public void loadSupplies(int number) throws InvalidOperationException {
        if (number <= 0) throw new InvalidOperationException("Equipment load amount must be positive.");
        supplyLevel = Math.min(SUPPLY_CAPACITY, supplyLevel + number);
    }

    @Override
    public void useSupplies(int number)
            throws InvalidOperationException, InsufficientResourceException {
        if (number < 0) throw new InvalidOperationException("Equipment amount cannot be negative.");
        if (number > supplyLevel)
            throw new InsufficientResourceException("Security unit " + getId() + " has insufficient equipment.");
        supplyLevel -= number;
    }

    /* ---------------- capability and suitability ---------------- */

    @Override public String getCapability() { return "SECURITY"; }
    @Override public String getType() { return "SECURITY_RESPONSE"; }

    private int requiredEquipment(Incident incident) {
        return (int) Math.ceil(incident.getWorkload());
    }

    @Override
    public boolean hasResourcesFor(Incident incident) throws InvalidOperationException {
        if (!canHandle(incident)) return false;
        return hasFuelFor(2.0 * incident.getDistanceFromBase())
                && supplyLevel >= requiredEquipment(incident);
    }

    
    @Override
    public double calculateDispatchScore(Incident incident, DispatchPolicy policy)
            throws InvalidOperationException {
        double score = super.calculateDispatchScore(incident, policy);
        if (incident instanceof SecurityIncident)
            score += ((SecurityIncident) incident).getThreatLevel();
        if (fuelLevel < policy.getLowFuelThreshold() * FUEL_CAPACITY)
            score += policy.getLowFuelPenalty();
        if (supplyLevel < policy.getLowSupplyThreshold() * SUPPLY_CAPACITY)
            score += policy.getLowSupplyPenalty();
        return score;
    }

    @Override
    public String getRejectionReason(Incident incident, DispatchPolicy policy)
            throws InvalidOperationException {
        if (!canHandle(incident)) return "Capability mismatch";
        if (!hasFuelFor(2.0 * incident.getDistanceFromBase()))
            return "Insufficient fuel for the round trip";
        if (supplyLevel < requiredEquipment(incident)) return "Insufficient security equipment";
        return ELIGIBLE;
    }

    /* ---------------- operations ---------------- */

    @Override
    public void move(double distance) throws InvalidOperationException, InsufficientResourceException {
        consumeFuel(distance);
        super.move(distance);
    }

    @Override
    public void performIncidentWork(Incident incident)
            throws InvalidOperationException, InsufficientResourceException {
        int kits = requiredEquipment(incident);
        useSupplies(kits);
        System.out.println("Security unit " + getId() + " deployed " + kits + " equipment kit(s) and secured the area.");
    }

    /* ---------------- persistence and display ---------------- */

    @Override
    public double[] snapshotResources() { return new double[] { fuelLevel, supplyLevel }; }

    @Override
    public void restoreResources(double[] s) throws InvalidOperationException { restoreResourceState(s[0], (int) s[1]); }

    public void restoreResourceState(double fuelLevel, int supplyLevel)
            throws InvalidOperationException {
        if (fuelLevel < 0 || fuelLevel > FUEL_CAPACITY || supplyLevel < 0 || supplyLevel > SUPPLY_CAPACITY)
            throw new InvalidOperationException("Invalid saved security-unit resource state.");
        this.fuelLevel = fuelLevel;
        this.supplyLevel = supplyLevel;
    }

    @Override
    public String displayInfo() {
        return super.displayInfo()
                + "\nFuel: " + fuelLevel + "/" + FUEL_CAPACITY + " L"
                + "\nSecurity Equipment: " + supplyLevel + "/" + SUPPLY_CAPACITY;
    }
}
