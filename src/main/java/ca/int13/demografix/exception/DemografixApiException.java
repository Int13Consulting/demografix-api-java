package ca.int13.demografix.exception;

/**
 * Raised when the API responds with a non-success HTTP status code.
 *
 * <p>Specific status codes are mapped to dedicated subtypes
 * ({@link AuthException}, {@link SubscriptionException}, {@link ValidationException},
 * {@link RateLimitException}); any other unexpected status is reported as a plain
 * {@code DemografixApiException}.
 */
public class DemografixApiException extends DemografixException {

    private static final long serialVersionUID = 1L;

    private final int statusCode;

    public DemografixApiException(int statusCode, String message) {
        super(message);
        this.statusCode = statusCode;
    }

    /** The HTTP status code returned by the API. */
    public int getStatusCode() {
        return statusCode;
    }
}
