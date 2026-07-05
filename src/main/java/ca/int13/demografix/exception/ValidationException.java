package ca.int13.demografix.exception;

/**
 * Raised when the API rejects the request parameters, for example a missing or malformed
 * name (HTTP {@code 422 Unprocessable Entity}).
 */
public class ValidationException extends DemografixApiException {

    private static final long serialVersionUID = 1L;

    public ValidationException(String message) {
        super(422, message);
    }
}
