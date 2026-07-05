package ca.int13.demografix.exception;

/**
 * Raised when the API rejects the request because the API key is missing or invalid
 * (HTTP {@code 401 Unauthorized}).
 */
public class AuthException extends DemografixApiException {

    private static final long serialVersionUID = 1L;

    public AuthException(String message) {
        super(401, message);
    }
}
