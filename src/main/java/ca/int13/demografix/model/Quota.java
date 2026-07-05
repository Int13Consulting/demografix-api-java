package ca.int13.demografix.model;

import java.util.Objects;
import java.util.Optional;

/**
 * A snapshot of the caller's request quota, read from the rate-limit headers of a response.
 *
 * <p>Every value is optional because the API only sends these headers on authenticated
 * requests; an unauthenticated (keyless) call returns a quota whose fields are all empty.
 */
public final class Quota {

    private final Integer limit;
    private final Integer remaining;
    private final Integer resetSeconds;

    public Quota(Integer limit, Integer remaining, Integer resetSeconds) {
        this.limit = limit;
        this.remaining = remaining;
        this.resetSeconds = resetSeconds;
    }

    /** A quota with no information, used when the API sends no rate-limit headers. */
    public static Quota empty() {
        return new Quota(null, null, null);
    }

    /** Total number of requests allowed in the current window. */
    public Optional<Integer> getLimit() {
        return Optional.ofNullable(limit);
    }

    /** Requests still available in the current window. */
    public Optional<Integer> getRemaining() {
        return Optional.ofNullable(remaining);
    }

    /** Seconds until the current window resets. */
    public Optional<Integer> getResetSeconds() {
        return Optional.ofNullable(resetSeconds);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Quota)) {
            return false;
        }
        Quota quota = (Quota) o;
        return Objects.equals(limit, quota.limit)
                && Objects.equals(remaining, quota.remaining)
                && Objects.equals(resetSeconds, quota.resetSeconds);
    }

    @Override
    public int hashCode() {
        return Objects.hash(limit, remaining, resetSeconds);
    }

    @Override
    public String toString() {
        return "Quota{limit=" + limit + ", remaining=" + remaining + ", resetSeconds=" + resetSeconds + '}';
    }
}
