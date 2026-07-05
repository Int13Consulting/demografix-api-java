package ca.int13.demografix.model;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * The nationality prediction for a single name, as returned by nationalize.io.
 *
 * <p>Instances are immutable. The candidate countries are ordered by descending probability;
 * the list may be empty when the API has no data for the name.
 */
public final class NationalizeResult {

    private final String name;
    private final List<CountryPrediction> country;
    private final transient Quota quota;

    public NationalizeResult(String name, List<CountryPrediction> country, Quota quota) {
        this.name = name;
        this.country = country == null ? Collections.emptyList() : List.copyOf(country);
        this.quota = quota;
    }

    /** The name that was queried, echoed back by the API. */
    public String getName() {
        return name;
    }

    /**
     * Candidate countries ordered by descending probability. Never {@code null}; empty when
     * the API has no data for the name.
     */
    public List<CountryPrediction> getCountries() {
        return country;
    }

    /** The single most likely country, or empty when there are no candidates. */
    public Optional<CountryPrediction> getTopCountry() {
        return country.isEmpty() ? Optional.empty() : Optional.of(country.get(0));
    }

    /** The request quota reported by the response. */
    public Quota getQuota() {
        return quota;
    }

    /** Returns a copy of this result with the given quota attached. */
    public NationalizeResult withQuota(Quota newQuota) {
        return new NationalizeResult(name, country, newQuota);
    }

    @Override
    public String toString() {
        return "NationalizeResult{name='" + name + "', country=" + country + '}';
    }
}
