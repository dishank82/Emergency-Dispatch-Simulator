package exceptions;


public class DuplicateIdException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DuplicateIdException(String message) {
        super(message);
    }

    public DuplicateIdException(String message, Throwable cause) {
        super(message, cause);
    }
}
