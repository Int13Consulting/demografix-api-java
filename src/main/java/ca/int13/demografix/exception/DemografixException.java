package ca.int13.demografix.exception;

/**
 * Base type for every error raised by the Demografix client.
 *
 * <p>Two broad families extend this class:
 * <ul>
 *   <li>{@link DemografixApiException} &mdash; the API returned a non-success HTTP status
 *       (invalid key, exhausted quota, bad parameters, &hellip;).</li>
 *   <li>{@link TransportException} &mdash; the request never produced a usable HTTP response
 *       (network failure, timeout, malformed body).</li>
 * </ul>
 *
 * <p>Catch this type to handle any client failure uniformly, or catch a specific
 * subtype to react to individual conditions.
 */
public class DemografixException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DemografixException(String message) {
        super(message);
    }

    public DemografixException(String message, Throwable cause) {
        super(message, cause);
    }
}
