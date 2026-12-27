package units;

import capabilities.BatteryPowered;
import dispatch.DispatchPolicy;
import exceptions.InsufficientResourceException;
import exceptions.InvalidOperationException;
import incidents.Incident;

/**
 * Search drone: flies directly, powered by a battery.
 * Capability: SEARCH.
 */
public class SearchDrone extends ResponseUnit implements BatteryPowered {

    public static final double BATTERY_CAPACITY = 100.0;
    public static final double TRAVEL_CONSUMPTION = 0.6; // battery units per km
    public static final double DIRECT_ROUTE_FACTOR = 0.85;
   

    private double batteryLevel;

    public SearchDrone(String id, String name, double maxSpeed, double batteryLevel)
            throws InvalidOperationException {
        super(id, name, maxSpeed);
        if (batteryLevel < 0 || batteryLevel > BATTERY_CAPACITY)
            throw new InvalidOperationException("Battery level must be between 0 and " + BATTERY_CAPACITY + ".");
        this.batteryLevel = batteryLevel;
    }

    /* ---------------- BatteryPowered ---------------- */

    @Override public double getBatteryLevel() { return batteryLevel; }
    @Override public double getBatteryCapacity() { return BATTERY_CAPACITY; }

    @Override
    public void recharge(double amount) throws InvalidOperationException {
        if (amount <= 0) throw new InvalidOperationException("Recharge amount must be positive.");
        batteryLevel = Math.min(BATTERY_CAPACITY, batteryLevel + amount);
    }

    @Override
    public double consumeBattery(double amount)
            throws InvalidOperationException, InsufficientResourceException {
        if (amount < 0) throw new InvalidOperationException("Battery amount cannot be negative.");
        if (amount > batteryLevel)
            throw new InsufficientResourceException("Drone " + getId() + " has insufficient battery.");
        batteryLevel = Math.max(0.0, batteryLevel - amount);
        return amount;
    }

    @Override
    public boolean hasBatteryFor(double amount) throws InvalidOperationException {
        if (amount < 0) throw new InvalidOperationException("Battery amount cannot be negative.");
        return amount <= batteryLevel;
    }

    /* ---------------- capability and suitability ---------------- */

    @Override public String getCapability() { return "SEARCH"; }
    @Override public String getType() { return "SEARCH_DRONE"; }

    /** A drone flies a more direct route than a road unit. */
    @Override
    public double estimateArrivalTime(double distance) throws InvalidOperationException {
        return super.estimateArrivalTime(distance) * DIRECT_ROUTE_FACTOR;
    }

   
    private double requiredBattery(Incident incident) {
        return 2.0 * incident.getDistanceFromBase() * TRAVEL_CONSUMPTION + incident.getWorkload();
    }

    @Override
    public boolean hasResourcesFor(Incident incident) throws InvalidOperationException {
        if (!canHandle(incident)) return false;
        return hasBatteryFor(requiredBattery(incident));
    }

    @Override
    public double calculateDispatchScore(Incident incident, DispatchPolicy policy)
            throws InvalidOperationException {
        double score = super.calculateDispatchScore(incident, policy);
        if (batteryLevel < policy.getLowBatteryThreshold() * BATTERY_CAPACITY)
            score += policy.getLowBatteryPenalty();
        return score;
    }

    @Override
    public String getRejectionReason(Incident incident, DispatchPolicy policy)
            throws InvalidOperationException {
        if (!canHandle(incident)) return "Capability mismatch";
        if (!hasBatteryFor(requiredBattery(incident))) return "Insufficient battery";
        return ELIGIBLE;
    }

    /* ---------------- operations ---------------- */

    @Override
    public void move(double distance) throws InvalidOperationException, InsufficientResourceException {
        if (distance < 0) throw new InvalidOperationException("Distance cannot be negative.");
        consumeBattery(distance * TRAVEL_CONSUMPTION);
        recordDistance(distance);
        System.out.println("Drone " + getId() + " flying " + distance + " km.");
    }

    @Override
    public void performIncidentWork(Incident incident)
            throws InvalidOperationException, InsufficientResourceException {
        double used = incident.getWorkload();
        consumeBattery(used);
        System.out.println("Drone " + getId() + " used " + used + " battery units searching.");
    }

    /* ---------------- persistence and display ---------------- */

    @Override
    public double[] snapshotResources() { return new double[] { batteryLevel }; }

    @Override
    public void restoreResources(double[] s) throws InvalidOperationException { restoreResourceState(s[0]); }

    public void restoreResourceState(double batteryLevel) throws InvalidOperationException {
        if (batteryLevel < 0 || batteryLevel > BATTERY_CAPACITY)
            throw new InvalidOperationException("Invalid saved drone battery state.");
        this.batteryLevel = batteryLevel;
    }

    @Override
    public String displayInfo() {
        return super.displayInfo()
                + "\nBattery: " + batteryLevel + "/" + BATTERY_CAPACITY + " units";
    }
}
