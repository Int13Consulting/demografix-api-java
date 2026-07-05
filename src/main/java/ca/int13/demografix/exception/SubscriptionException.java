package ca.int13.demografix.exception;

/**
 * Raised when the API key is recognised but the associated subscription is not active,
 * for example because it has expired or payment is required (HTTP {@code 402 Payment Required}).
 */
public class SubscriptionException extends DemografixApiException {

    private static final long serialVersionUID = 1L;

    public SubscriptionException(String message) {
        super(402, message);
    }
}
