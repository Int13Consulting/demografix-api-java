package ca.int13.demografix.model;

import java.util.Optional;

/**
 * The gender prediction for a single name, as returned by genderize.io.
 *
 * <p>Instances are immutable. When the API cannot determine a gender, {@link #getGender()}
 * is empty and {@link #getProbability()} is {@code 0.0}.
 */
public final class GenderizeResult {

    private final String name;
    private final String gender;
    private final double probability;
    private final long count;
    private final transient Quota quota;

    public GenderizeResult(String name, String gender, double probability, long count, Quota quota) {
        this.name = name;
        this.gender = gender;
        this.probability = probability;
        this.count = count;
        this.quota = quota;
    }

    /** The name that was queried, echoed back by the API. */
    public String getName() {
        return name;
    }

    /** The predicted gender, or empty when the API could not determine one. */
    public Optional<Gender> getGender() {
        return Gender.fromApiValue(gender);
    }

    /** The raw gender string from the API ({@code "male"}, {@code "female"}, or {@code null}). */
    public String getRawGender() {
        return gender;
    }

    /** Certainty of the prediction, from {@code 0.0} to {@code 1.0}. */
    public double getProbability() {
        return probability;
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
    public GenderizeResult withQuota(Quota newQuota) {
        return new GenderizeResult(name, gender, probability, count, newQuota);
    }

    @Override
    public String toString() {
        return "GenderizeResult{name='" + name + "', gender=" + gender
                + ", probability=" + probability + ", count=" + count + '}';
    }
}
