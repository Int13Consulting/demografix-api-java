package ca.int13.demografix.internal;

import ca.int13.demografix.model.Quota;

/**
 * A successful HTTP response reduced to the two things the client needs: the JSON body
 * and the quota parsed from the rate-limit headers.
 */
public final class RawResponse {

    private final String body;
    private final Quota quota;

    public RawResponse(String body, Quota quota) {
        this.body = body;
        this.quota = quota;
    }

    /** The raw response body. */
    public String body() {
        return body;
    }

    /** The quota parsed from the response headers. */
    public Quota quota() {
        return quota;
    }
}
