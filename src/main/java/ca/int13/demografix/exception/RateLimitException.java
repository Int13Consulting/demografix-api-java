package ca.int13.demografix.exception;

/**
 * Raised when the request quota for the current time window has been exhausted
 * (HTTP {@code 429 Too Many Requests}).
 *
 * <p>{@link #getResetSeconds()} reports how many seconds remain until the quota
 * window resets, when the API provides that information.
 */
public class RateLimitException extends DemografixApiException {

    private static final long serialVersionUID = 1L;

    private final Integer resetSeconds;

    public RateLimitException(String message, Integer resetSeconds) {
        super(429, message);
        this.resetSeconds = resetSeconds;
    }

    /**
     * Seconds until the quota window resets, or {@code null} if the API did not report it.
     */
    public Integer getResetSeconds() {
        return resetSeconds;
    }
}
