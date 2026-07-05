package ca.int13.demografix.model;

import com.google.gson.annotations.SerializedName;

/**
 * A single country candidate within a {@link NationalizeResult}, pairing an ISO 3166-1
 * alpha-2 country code with the probability that the name originates there.
 */
public final class CountryPrediction {

    @SerializedName("country_id")
    private final String countryId;
    private final double probability;

    public CountryPrediction(String countryId, double probability) {
        this.countryId = countryId;
        this.probability = probability;
    }

    /** ISO 3166-1 alpha-2 country code, e.g. {@code "US"}, {@code "UA"}. */
    public String getCountryId() {
        return countryId;
    }

    /** Certainty that the name originates in this country, from {@code 0.0} to {@code 1.0}. */
    public double getProbability() {
        return probability;
    }

    @Override
    public String toString() {
        return "CountryPrediction{countryId='" + countryId + "', probability=" + probability + '}';
    }
}
