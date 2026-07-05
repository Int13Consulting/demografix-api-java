package ca.int13.demografix.exception;

/**
 * Raised when a request could not be completed into a usable HTTP response:
 * a network error, timeout, interrupted call, or an unparseable response body.
 */
public class TransportException extends DemografixException {

    private static final long serialVersionUID = 1L;

    public TransportException(String message, Throwable cause) {
        super(message, cause);
    }

    public TransportException(String message) {
        super(message);
    }
}
