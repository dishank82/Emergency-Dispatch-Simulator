package exceptions;


public class InsufficientResourceException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public InsufficientResourceException(String message) {
        super(message);
    }

    public InsufficientResourceException(String message, Throwable cause) {
        super(message, cause);
    }
}
