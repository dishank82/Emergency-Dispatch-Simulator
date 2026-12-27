package capabilities;
import exceptions.InvalidOperationException;
import exceptions.InsufficientResourceException;

public interface BatteryPowered {
    void recharge(double amount) throws InvalidOperationException;
    double getBatteryLevel() throws InvalidOperationException ,  InsufficientResourceException;
    double getBatteryCapacity() throws InsufficientResourceException , InvalidOperationException;
    double consumeBattery(double amount) throws InvalidOperationException, InsufficientResourceException;
    boolean hasBatteryFor(double amount) throws InvalidOperationException , InsufficientResourceException;  ;
}
