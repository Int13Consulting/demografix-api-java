package ca.int13.demografix.model;

import java.util.Optional;

/**
 * The age prediction for a single name, as returned by agify.io.
 *
 * <p>Instances are immutable. When the API has no data for the name, {@link #getAge()}
 * is empty and {@link #getCount()} is {@code 0}.
 */
public final class AgifyResult {

    private final String name;
    private final Integer age;
    private final long count;
    private final transient Quota quota;

    public AgifyResult(String name, Integer age, long count, Quota quota) {
        this.name = name;
        this.age = age;
        this.count = count;
        this.quota = quota;
    }

    /** The name that was queried, echoed back by the API. */
    public String getName() {
        return name;
    }

    /** The predicted age, or empty when the API has no data for the name. */
    public Optional<Integer> getAge() {
        return Optional.ofNullable(age);
    }

    /** Number of data rows the prediction is based on. */
    public long getCount() {
        return count;
    }

    /** The request quota reported by the response. */
    public Quota getQuota() {
        return quota;
    }

    /** Returns a copy of this result with the given quota attached. */
    public AgifyResult withQuota(Quota newQuota) {
        return new AgifyResult(name, age, count, newQuota);
    }

    @Override
    public String toString() {
        return "AgifyResult{name='" + name + "', age=" + age + ", count=" + count + '}';
    }
}
