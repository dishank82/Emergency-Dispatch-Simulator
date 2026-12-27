package units;

import capabilities.FuelPowered;
import capabilities.WaterCarrier;
import dispatch.DispatchPolicy;
import exceptions.InsufficientResourceException;
import exceptions.InvalidOperationException;
import incidents.Incident;

/**
 * Fire engine: a ground unit that burns fuel and carries water.
 * Capability: FIRE.
 */
public class FireEngine extends GroundResponseUnit implements FuelPowered, WaterCarrier {

    public static final double FUEL_CAPACITY = 150.0;   // litres
    public static final double FUEL_EFFICIENCY = 5.0;   // km per litre
    public static final double WATER_CAPACITY = 3000.0; // litres
    

    private double fuelLevel;
    private double waterLevel;

    public FireEngine(String id, String name, double maxSpeed, double trafficFactor,
                      double fuelLevel, double waterLevel) throws InvalidOperationException {
        super(id, name, maxSpeed, trafficFactor);
        if (fuelLevel < 0 || fuelLevel > FUEL_CAPACITY)
            throw new InvalidOperationException("Fuel level must be between 0 and " + FUEL_CAPACITY + ".");
        if (waterLevel < 0 || waterLevel > WATER_CAPACITY)
            throw new InvalidOperationException("Water level must be between 0 and " + WATER_CAPACITY + ".");
        this.fuelLevel = fuelLevel;
        this.waterLevel = waterLevel;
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
            throw new InsufficientResourceException("Fire engine " + getId() + " has insufficient fuel.");
        fuelLevel = Math.max(0.0, fuelLevel - required);
        return required;
    }

    @Override
    public boolean hasFuelFor(double distance) throws InvalidOperationException {
        if (distance < 0) throw new InvalidOperationException("Distance cannot be negative.");
        return distance / FUEL_EFFICIENCY <= fuelLevel;
    }

    /* ---------------- WaterCarrier ---------------- */

    @Override public double getWaterLevel() { return waterLevel; }
    @Override public double getWaterCapacity() { return WATER_CAPACITY; }

    @Override
    public void refillWater(double amount) throws InvalidOperationException {
        if (amount <= 0) throw new InvalidOperationException("Water refill amount must be positive.");
        waterLevel = Math.min(WATER_CAPACITY, waterLevel + amount);
    }

    @Override
    public void useWater(double amount)
            throws InvalidOperationException, InsufficientResourceException {
        if (amount < 0) throw new InvalidOperationException("Water amount cannot be negative.");
        if (amount > waterLevel)
            throw new InsufficientResourceException("Fire engine " + getId() + " has insufficient water.");
        waterLevel = Math.max(0.0, waterLevel - amount);
    }

    /* ---------------- capability and suitability ---------------- */

    @Override public String getCapability() { return "FIRE"; }
    @Override public String getType() { return "FIRE_ENGINE"; }

    @Override
    public boolean hasResourcesFor(Incident incident) throws InvalidOperationException {
        if (!canHandle(incident)) return false;
        return hasFuelFor(2.0 * incident.getDistanceFromBase())
                && waterLevel>= incident.getWorkload();
    }

    @Override
    public double calculateDispatchScore(Incident incident, DispatchPolicy policy)
            throws InvalidOperationException {
        double score = super.calculateDispatchScore(incident, policy);
        if (fuelLevel < policy.getLowFuelThreshold() * FUEL_CAPACITY)
            score += policy.getLowFuelPenalty();
        if (waterLevel < policy.getLowWaterThreshold() * WATER_CAPACITY)
            score += policy.getLowWaterPenalty();
        return score;
    }

    @Override
    public String getRejectionReason(Incident incident, DispatchPolicy policy)
            throws InvalidOperationException {
        if (!canHandle(incident)) return "Capability mismatch";
        if (!hasFuelFor(2.0 * incident.getDistanceFromBase()))
            return "Insufficient fuel for the round trip";
        if (waterLevel < incident.getWorkload())
            return "Insufficient water";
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
        double water = incident.getWorkload();
        useWater(water);
        System.out.println("Fire engine " + getId() + " discharged " + water + " litres of water.");
    }

    /* ---------------- persistence and display ---------------- */

    @Override
    public double[] snapshotResources() { return new double[] { fuelLevel, waterLevel }; }

    @Override
    public void restoreResources(double[] s) throws InvalidOperationException { restoreResourceState(s[0], s[1]); }

    public void restoreResourceState(double fuelLevel, double waterLevel)
            throws InvalidOperationException {
        if (fuelLevel < 0 || fuelLevel > FUEL_CAPACITY || waterLevel < 0 || waterLevel > WATER_CAPACITY)
            throw new InvalidOperationException("Invalid saved fire-engine resource state.");
        this.fuelLevel = fuelLevel;
        this.waterLevel = waterLevel;
    }

    @Override
    public String displayInfo() {
        return super.displayInfo()
                + "\nFuel: " + fuelLevel + "/" + FUEL_CAPACITY + " L"
                + "\nWater: " + waterLevel + "/" + WATER_CAPACITY + " L";
    }
}
