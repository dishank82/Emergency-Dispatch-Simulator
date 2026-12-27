package dispatch;

public class DispatchPolicy {
    private double lowFuelThreshold;
    private double lowFuelPenalty;
    private double lowBatteryThreshold;
    private double lowBatteryPenalty;
    private double lowWaterThreshold;
    private double lowWaterPenalty;
    private double lowSupplyThreshold;
    private double lowSupplyPenalty;

    public static final double LOW_FUEL_THRESHOLD = 0.25;
    public static final double LOW_FUEL_PENALTY = 12.0;
    public static final double LOW_BATTERY_THRESHOLD = 0.30;
    public static final double LOW_BATTERY_PENALTY = 15.0;
    public static final double LOW_WATER_THRESHOLD = 0.40;
    public static final double LOW_WATER_PENALTY = 20.0;
    public static final double LOW_SUPPLY_THRESHOLD = 0.25;
    public static final double LOW_SUPPLY_PENALTY = 10.0;

    public DispatchPolicy() {
           this(LOW_FUEL_THRESHOLD, LOW_FUEL_PENALTY,
               LOW_BATTERY_THRESHOLD, LOW_BATTERY_PENALTY,
               LOW_WATER_THRESHOLD, LOW_WATER_PENALTY,
               LOW_SUPPLY_THRESHOLD, LOW_SUPPLY_PENALTY);
    }

    public DispatchPolicy(double lowFuelThreshold, double lowFuelPenalty,
                          double lowBatteryThreshold, double lowBatteryPenalty,
                          double lowWaterThreshold, double lowWaterPenalty,
                          double lowSupplyThreshold, double lowSupplyPenalty) {
        validateThreshold(lowFuelThreshold);
        validateThreshold(lowBatteryThreshold);
        validateThreshold(lowWaterThreshold);
        validateThreshold(lowSupplyThreshold);
        if (lowFuelPenalty < 0 || lowBatteryPenalty < 0 || lowWaterPenalty < 0 || lowSupplyPenalty < 0)
            throw new IllegalArgumentException("Penalties cannot be negative.");
        this.lowFuelThreshold = lowFuelThreshold;
        this.lowFuelPenalty = lowFuelPenalty;
        this.lowBatteryThreshold = lowBatteryThreshold;
        this.lowBatteryPenalty = lowBatteryPenalty;
        this.lowWaterThreshold = lowWaterThreshold;
        this.lowWaterPenalty = lowWaterPenalty;
        this.lowSupplyThreshold = lowSupplyThreshold;
        this.lowSupplyPenalty = lowSupplyPenalty;
    }

    private void validateThreshold(double x) {
        if (x < 0 || x > 1) throw new IllegalArgumentException("Threshold must be between 0 and 1.");
    }

    public double getLowFuelThreshold() { return lowFuelThreshold; }
    public double getLowFuelPenalty() { return lowFuelPenalty; }
    public double getLowBatteryThreshold() { return lowBatteryThreshold; }
    public double getLowBatteryPenalty() { return lowBatteryPenalty; }
    public double getLowWaterThreshold() { return lowWaterThreshold; }
    public double getLowWaterPenalty() { return lowWaterPenalty; }
    public double getLowSupplyThreshold() { return lowSupplyThreshold; }
    public double getLowSupplyPenalty() { return lowSupplyPenalty; }

    public void setLowFuelThreshold(double value) { validateThreshold(value); lowFuelThreshold = value; }
    public void setLowFuelPenalty(double value) { if (value < 0) throw new IllegalArgumentException("Penalty cannot be negative."); lowFuelPenalty = value; }
    public void setLowBatteryThreshold(double value) { validateThreshold(value); lowBatteryThreshold = value; }
    public void setLowBatteryPenalty(double value) { if (value < 0) throw new IllegalArgumentException("Penalty cannot be negative."); lowBatteryPenalty = value; }
    public void setLowWaterThreshold(double value) { validateThreshold(value); lowWaterThreshold = value; }
    public void setLowWaterPenalty(double value) { if (value < 0) throw new IllegalArgumentException("Penalty cannot be negative."); lowWaterPenalty = value; }
    public void setLowSupplyThreshold(double value) { validateThreshold(value); lowSupplyThreshold = value; }
    public void setLowSupplyPenalty(double value) { if (value < 0) throw new IllegalArgumentException("Penalty cannot be negative."); lowSupplyPenalty = value; }
}