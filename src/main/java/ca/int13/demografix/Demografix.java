package ca.int13.demografix;

import ca.int13.demografix.exception.TransportException;
import ca.int13.demografix.internal.HttpTransport;
import ca.int13.demografix.internal.RawResponse;
import ca.int13.demografix.model.AgifyResult;
import ca.int13.demografix.model.GenderizeResult;
import ca.int13.demografix.model.NationalizeResult;
import ca.int13.demografix.model.Quota;
import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Client for the Demografix APIs: predict gender, age, and nationality from a first name.
 *
 * <p>It wraps the three underlying services &mdash; genderize.io, agify.io, and
 * nationalize.io &mdash; behind one immutable, thread-safe object. A single API key (from
 * any of the three services) works across all of them; without a key the APIs still answer
 * but with a smaller shared daily quota.
 *
 * <h2>Usage</h2>
 * <pre>{@code
 * // Keyless (subject to the free shared quota):
 * Demografix client = Demografix.create();
 *
 * // With an API key:
 * Demografix client = Demografix.builder().apiKey("YOUR_API_KEY").build();
 *
 * GenderizeResult g = client.genderize("peter");
 * g.getGender().ifPresent(gender -> System.out.println(gender + " @ " + g.getProbability()));
 *
 * AgifyResult a = client.agify("peter");
 * a.getAge().ifPresent(age -> System.out.println("~" + age + " years old"));
 *
 * NationalizeResult n = client.nationalize("peter");
 * n.getTopCountry().ifPresent(c -> System.out.println(c.getCountryId()));
 * }</pre>
 *
 * <p>Instances are immutable and safe to share between threads. Build one and reuse it.
 */
public final class Demografix {

    /** Default genderize.io base URL. */
    public static final String DEFAULT_GENDERIZE_URL = "https://api.genderize.io";
    /** Default agify.io base URL. */
    public static final String DEFAULT_AGIFY_URL = "https://api.agify.io";
    /** Default nationalize.io base URL. */
    public static final String DEFAULT_NATIONALIZE_URL = "https://api.nationalize.io";

    /** Maximum number of names allowed in a single batch request. */
    public static final int MAX_BATCH_SIZE = 10;

    private static final String DEFAULT_USER_AGENT = "demografix-java/1.0.0 (+https://github.com/Int13Consulting/demografix-api-java)";
    private static final Duration DEFAULT_CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration DEFAULT_REQUEST_TIMEOUT = Duration.ofSeconds(30);

    private final HttpTransport transport;
    private final Gson gson;
    private final String genderizeUrl;
    private final String agifyUrl;
    private final String nationalizeUrl;

    private Demografix(Builder builder) {
        HttpClient httpClient = builder.httpClient != null
                ? builder.httpClient
                : HttpClient.newBuilder().connectTimeout(builder.connectTimeout).build();
        this.transport = new HttpTransport(httpClient, builder.apiKey, builder.userAgent, builder.requestTimeout);
        this.gson = new Gson();
        this.genderizeUrl = builder.genderizeUrl;
        this.agifyUrl = builder.agifyUrl;
        this.nationalizeUrl = builder.nationalizeUrl;
    }

    /** Creates a keyless client with default settings. */
    public static Demografix create() {
        return builder().build();
    }

    /** Creates a client authenticated with the given API key and default settings. */
    public static Demografix withApiKey(String apiKey) {
        return builder().apiKey(apiKey).build();
    }

    /** Returns a new builder for customising the client. */
    public static Builder builder() {
        return new Builder();
    }

    // ------------------------------------------------------------------
    // Gender
    // ------------------------------------------------------------------

    /** Predicts the gender for a single name. */
    public GenderizeResult genderize(String name) {
        return genderize(name, null);
    }

    /**
     * Predicts the gender for a single name, localised to a country.
     *
     * @param countryId ISO 3166-1 alpha-2 code, or {@code null} for a global prediction
     */
    public GenderizeResult genderize(String name, String countryId) {
        requireName(name);
        RawResponse raw = transport.fetch(genderizeUrl, List.of(name), countryId);
        return parse(raw.body(), GenderizeResult.class).withQuota(raw.quota());
    }

    /** Predicts the gender for up to {@value #MAX_BATCH_SIZE} names in one request. */
    public List<GenderizeResult> genderizeBatch(List<String> names) {
        return genderizeBatch(names, null);
    }

    /**
     * Predicts the gender for up to {@value #MAX_BATCH_SIZE} names in one request, localised
     * to a country.
     *
     * @param countryId ISO 3166-1 alpha-2 code, or {@code null} for a global prediction
     */
    public List<GenderizeResult> genderizeBatch(List<String> names, String countryId) {
        requireNames(names);
        RawResponse raw = transport.fetch(genderizeUrl, names, countryId);
        return attachQuota(parseArray(raw.body(), GenderizeResult[].class), raw.quota(), GenderizeResult::withQuota);
    }

    // ------------------------------------------------------------------
    // Age
    // ------------------------------------------------------------------

    /** Predicts the age for a single name. */
    public AgifyResult agify(String name) {
        return agify(name, null);
    }

    /**
     * Predicts the age for a single name, localised to a country.
     *
     * @param countryId ISO 3166-1 alpha-2 code, or {@code null} for a global prediction
     */
    public AgifyResult agify(String name, String countryId) {
        requireName(name);
        RawResponse raw = transport.fetch(agifyUrl, List.of(name), countryId);
        return parse(raw.body(), AgifyResult.class).withQuota(raw.quota());
    }

    /** Predicts the age for up to {@value #MAX_BATCH_SIZE} names in one request. */
    public List<AgifyResult> agifyBatch(List<String> names) {
        return agifyBatch(names, null);
    }

    /**
     * Predicts the age for up to {@value #MAX_BATCH_SIZE} names in one request, localised to a
     * country.
     *
     * @param countryId ISO 3166-1 alpha-2 code, or {@code null} for a global prediction
     */
    public List<AgifyResult> agifyBatch(List<String> names, String countryId) {
        requireNames(names);
        RawResponse raw = transport.fetch(agifyUrl, names, countryId);
        return attachQuota(parseArray(raw.body(), AgifyResult[].class), raw.quota(), AgifyResult::withQuota);
    }

    // ------------------------------------------------------------------
    // Nationality
    // ------------------------------------------------------------------

    /** Predicts the likely nationality (countries) for a single name. */
    public NationalizeResult nationalize(String name) {
        requireName(name);
        RawResponse raw = transport.fetch(nationalizeUrl, List.of(name), null);
        return parse(raw.body(), NationalizeResult.class).withQuota(raw.quota());
    }

    /** Predicts the likely nationality for up to {@value #MAX_BATCH_SIZE} names in one request. */
    public List<NationalizeResult> nationalizeBatch(List<String> names) {
        requireNames(names);
        RawResponse raw = transport.fetch(nationalizeUrl, names, null);
        return attachQuota(parseArray(raw.body(), NationalizeResult[].class), raw.quota(), NationalizeResult::withQuota);
    }

    // ------------------------------------------------------------------
    // Internals
    // ------------------------------------------------------------------

    private <T> T parse(String body, Class<T> type) {
        try {
            T value = gson.fromJson(body, type);
            if (value == null) {
                throw new TransportException("API returned an empty response body");
            }
            return value;
        } catch (JsonSyntaxException e) {
            throw new TransportException("Could not parse API response as JSON", e);
        }
    }

    private <T> T[] parseArray(String body, Class<T[]> type) {
        try {
            T[] value = gson.fromJson(body, type);
            if (value == null) {
                throw new TransportException("API returned an empty response body");
            }
            return value;
        } catch (JsonSyntaxException e) {
            throw new TransportException("Could not parse API response as JSON", e);
        }
    }

    private <T> List<T> attachQuota(T[] parsed, Quota quota, java.util.function.BiFunction<T, Quota, T> withQuota) {
        List<T> results = new ArrayList<>(parsed.length);
        for (T item : parsed) {
            results.add(withQuota.apply(item, quota));
        }
        return List.copyOf(results);
    }

    private static void requireName(String name) {
        Objects.requireNonNull(name, "name must not be null");
        if (name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
    }

    private static void requireNames(List<String> names) {
        Objects.requireNonNull(names, "names must not be null");
        if (names.isEmpty()) {
            throw new IllegalArgumentException("names must not be empty");
        }
        if (names.size() > MAX_BATCH_SIZE) {
            throw new IllegalArgumentException(
                    "batch size " + names.size() + " exceeds the maximum of " + MAX_BATCH_SIZE);
        }
        for (String name : names) {
            requireName(name);
        }
    }

    /**
     * Builds {@link Demografix} instances.
     *
     * <p>Every setting has a sensible default; the only value most callers set is
     * {@link #apiKey(String)}.
     */
    public static final class Builder {
        private String apiKey;
        private HttpClient httpClient;
        private Duration connectTimeout = DEFAULT_CONNECT_TIMEOUT;
        private Duration requestTimeout = DEFAULT_REQUEST_TIMEOUT;
        private String userAgent = DEFAULT_USER_AGENT;
        private String genderizeUrl = DEFAULT_GENDERIZE_URL;
        private String agifyUrl = DEFAULT_AGIFY_URL;
        private String nationalizeUrl = DEFAULT_NATIONALIZE_URL;

        private Builder() {
        }

        /** Sets the API key sent with every request. Omit for keyless access. */
        public Builder apiKey(String apiKey) {
            this.apiKey = apiKey;
            return this;
        }

        /**
         * Supplies a pre-configured {@link HttpClient}. When set, {@link #connectTimeout(Duration)}
         * is ignored (configure the timeout on your client instead).
         */
        public Builder httpClient(HttpClient httpClient) {
            this.httpClient = httpClient;
            return this;
        }

        /** Connection timeout used when the client builds its own {@link HttpClient}. */
        public Builder connectTimeout(Duration connectTimeout) {
            this.connectTimeout = Objects.requireNonNull(connectTimeout, "connectTimeout");
            return this;
        }

        /** Per-request timeout applied to every call. */
        public Builder requestTimeout(Duration requestTimeout) {
            this.requestTimeout = Objects.requireNonNull(requestTimeout, "requestTimeout");
            return this;
        }

        /** Overrides the {@code User-Agent} header sent with every request. */
        public Builder userAgent(String userAgent) {
            this.userAgent = Objects.requireNonNull(userAgent, "userAgent");
            return this;
        }

        /** Overrides the genderize.io base URL (primarily for testing). */
        public Builder genderizeUrl(String genderizeUrl) {
            this.genderizeUrl = Objects.requireNonNull(genderizeUrl, "genderizeUrl");
            return this;
        }

        /** Overrides the agify.io base URL (primarily for testing). */
        public Builder agifyUrl(String agifyUrl) {
            this.agifyUrl = Objects.requireNonNull(agifyUrl, "agifyUrl");
            return this;
        }

        /** Overrides the nationalize.io base URL (primarily for testing). */
        public Builder nationalizeUrl(String nationalizeUrl) {
            this.nationalizeUrl = Objects.requireNonNull(nationalizeUrl, "nationalizeUrl");
            return this;
        }

        /** Builds the immutable client. */
        public Demografix build() {
            return new Demografix(this);
        }
    }
}
