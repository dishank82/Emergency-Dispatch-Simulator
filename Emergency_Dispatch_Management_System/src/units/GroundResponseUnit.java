package units;

import exceptions.InsufficientResourceException;
import exceptions.InvalidOperationException;

public class GroundResponseUnit extends ResponseUnit {

    private double trafficFactor;

    public GroundResponseUnit(String id, String name, double maxSpeed, double trafficFactor)
            throws InvalidOperationException {
        super(id, name, maxSpeed);
        if (trafficFactor < 1.0)
            throw new InvalidOperationException("Traffic factor must be at least 1.0.");
        this.trafficFactor = trafficFactor;
    }

    public double getTrafficFactor() { return trafficFactor; }

    @Override
    public String getType() { return "GROUND_UNIT"; }

    /** Road travel is slowed down by the traffic factor. */
    @Override
    public double estimateArrivalTime(double distance) throws InvalidOperationException {
        return super.estimateArrivalTime(distance) * trafficFactor;
    }

    
    @Override
    public void move(double distance) throws InvalidOperationException, InsufficientResourceException {
        recordDistance(distance);
        System.out.println("Ground unit " + getId() + " travelling " + distance
            + " km by road (traffic factor " + trafficFactor + ").");
    }

    @Override
    public String displayInfo() {
        return super.displayInfo() + "\nTraffic Factor: " + trafficFactor;
    }
}
