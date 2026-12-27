package exceptions;


public class NoSuitableUnitException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public NoSuitableUnitException(String message) {
        super(message);
    }

    public NoSuitableUnitException(String message, Throwable cause) {
        super(message, cause);
    }
}
