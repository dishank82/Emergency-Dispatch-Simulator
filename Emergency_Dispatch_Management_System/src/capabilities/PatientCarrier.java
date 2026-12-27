package capabilities;
import exceptions.InvalidOperationException;
import exceptions.InsufficientResourceException;

public interface PatientCarrier {
    void boardPatients(int number) throws InvalidOperationException , InsufficientResourceException;
    void releasePatients(int number) throws InvalidOperationException , InsufficientResourceException;
    int getPatientCapacity();
    int getCurrentPatients();
}
