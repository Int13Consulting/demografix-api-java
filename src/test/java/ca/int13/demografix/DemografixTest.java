package ca.int13.demografix;

import ca.int13.demografix.exception.AuthException;
import ca.int13.demografix.exception.DemografixApiException;
import ca.int13.demografix.exception.RateLimitException;
import ca.int13.demografix.exception.SubscriptionException;
import ca.int13.demografix.exception.TransportException;
import ca.int13.demografix.exception.ValidationException;
import ca.int13.demografix.model.AgifyResult;
import ca.int13.demografix.model.CountryPrediction;
import ca.int13.demografix.model.Gender;
import ca.int13.demografix.model.GenderizeResult;
import ca.int13.demografix.model.NationalizeResult;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DemografixTest {

    private MockApi api;

    @BeforeEach
    void setUp() {
        api = new MockApi();
    }

    @AfterEach
    void tearDown() {
        api.close();
    }

    private Demografix clientWithKey(String key) {
        return Demografix.builder()
                .apiKey(key)
                .genderizeUrl(api.baseUrl())
                .agifyUrl(api.baseUrl())
                .nationalizeUrl(api.baseUrl())
                .build();
    }

    private Demografix client() {
        return Demografix.builder()
                .genderizeUrl(api.baseUrl())
                .agifyUrl(api.baseUrl())
                .nationalizeUrl(api.baseUrl())
                .build();
    }

    // ---------------- genderize ----------------

    @Test
    void genderizeParsesAllFields() {
        api.respondWith(200, "{\"name\":\"peter\",\"gender\":\"male\",\"probability\":0.99,\"count\":165452}");

        GenderizeResult r = client().genderize("peter");

        assertEquals("peter", r.getName());
        assertEquals(Gender.MALE, r.getGender().orElseThrow());
        assertEquals("male", r.getRawGender());
        assertEquals(0.99, r.getProbability(), 1e-9);
        assertEquals(165452L, r.getCount());
    }

    @Test
    void genderizeBuildsSingleNameQueryWithApiKey() {
        api.respondWith(200, "{\"name\":\"peter\",\"gender\":\"male\",\"probability\":0.99,\"count\":10}");

        clientWithKey("SECRET").genderize("peter");

        assertEquals("GET", api.lastMethod());
        String query = api.lastRawQuery();
        assertTrue(query.contains("name=peter"), query);
        assertTrue(query.contains("apikey=SECRET"), query);
        assertFalse(query.contains("name%5B%5D"), "single request must not use name[] form: " + query);
    }

    @Test
    void genderizeSendsExpectedHeaders() {
        api.respondWith(200, "{\"name\":\"x\",\"gender\":null,\"probability\":0.0,\"count\":0}");

        client().genderize("x");

        assertTrue(api.lastUserAgent().startsWith("demografix-java/"), api.lastUserAgent());
        assertEquals("application/json", api.lastAccept());
    }

    @Test
    void genderizeHandlesIndeterminateGender() {
        api.respondWith(200, "{\"name\":\"asdf\",\"gender\":null,\"probability\":0.0,\"count\":0}");

        GenderizeResult r = client().genderize("asdf");

        assertTrue(r.getGender().isEmpty());
        assertNull(r.getRawGender());
        assertEquals(0.0, r.getProbability(), 1e-9);
    }

    @Test
    void genderizeIncludesCountryId() {
        api.respondWith(200, "{\"name\":\"peter\",\"gender\":\"male\",\"probability\":0.9,\"count\":5}");

        client().genderize("peter", "US");

        assertTrue(api.lastRawQuery().contains("country_id=US"), api.lastRawQuery());
    }

    @Test
    void genderizeOmitsApiKeyWhenKeyless() {
        api.respondWith(200, "{\"name\":\"peter\",\"gender\":\"male\",\"probability\":0.9,\"count\":5}");

        client().genderize("peter");

        assertFalse(api.lastRawQuery().contains("apikey"), api.lastRawQuery());
    }

    // ---------------- quota ----------------

    @Test
    void quotaIsParsedFromHeaders() {
        api.header("X-Rate-Limit-Limit", "1000")
                .header("X-Rate-Limit-Remaining", "997")
                .header("X-Rate-Reset", "3600")
                .respondWith(200, "{\"name\":\"peter\",\"gender\":\"male\",\"probability\":0.9,\"count\":5}");

        GenderizeResult r = client().genderize("peter");

        assertEquals(1000, r.getQuota().getLimit().orElseThrow());
        assertEquals(997, r.getQuota().getRemaining().orElseThrow());
        assertEquals(3600, r.getQuota().getResetSeconds().orElseThrow());
    }

    @Test
    void quotaIsEmptyWhenNoHeaders() {
        api.respondWith(200, "{\"name\":\"peter\",\"gender\":\"male\",\"probability\":0.9,\"count\":5}");

        GenderizeResult r = client().genderize("peter");

        assertTrue(r.getQuota().getLimit().isEmpty());
        assertTrue(r.getQuota().getRemaining().isEmpty());
        assertTrue(r.getQuota().getResetSeconds().isEmpty());
    }

    // ---------------- batch ----------------

    @Test
    void genderizeBatchBuildsNameArrayQueryAndAttachesQuota() {
        api.header("X-Rate-Limit-Remaining", "42")
                .respondWith(200, "[{\"name\":\"michael\",\"gender\":\"male\",\"probability\":0.98,\"count\":100},"
                        + "{\"name\":\"jane\",\"gender\":\"female\",\"probability\":0.95,\"count\":80}]");

        List<GenderizeResult> results = client().genderizeBatch(List.of("michael", "jane"));

        // name[] appears twice (URL-encoded as name%5B%5D)
        String query = api.lastRawQuery();
        int first = query.indexOf("name%5B%5D=");
        int second = query.indexOf("name%5B%5D=", first + 1);
        assertTrue(first >= 0 && second > first, "expected two name[] params: " + query);

        assertEquals(2, results.size());
        assertEquals(Gender.MALE, results.get(0).getGender().orElseThrow());
        assertEquals(Gender.FEMALE, results.get(1).getGender().orElseThrow());
        assertEquals(42, results.get(0).getQuota().getRemaining().orElseThrow());
        assertEquals(42, results.get(1).getQuota().getRemaining().orElseThrow());
    }

    @Test
    void batchRejectsTooManyNames() {
        List<String> eleven = List.of("a", "b", "c", "d", "e", "f", "g", "h", "i", "j", "k");
        assertThrows(IllegalArgumentException.class, () -> client().genderizeBatch(eleven));
    }

    @Test
    void batchRejectsEmptyList() {
        assertThrows(IllegalArgumentException.class, () -> client().agifyBatch(List.of()));
    }

    // ---------------- validation ----------------

    @Test
    void blankNameRejected() {
        assertThrows(IllegalArgumentException.class, () -> client().genderize("   "));
    }

    @Test
    void nullNameRejected() {
        assertThrows(NullPointerException.class, () -> client().genderize(null));
    }

    // ---------------- agify ----------------

    @Test
    void agifyParsesAge() {
        api.respondWith(200, "{\"name\":\"peter\",\"age\":61,\"count\":9482}");

        AgifyResult r = client().agify("peter");

        assertEquals(61, r.getAge().orElseThrow());
        assertEquals(9482L, r.getCount());
    }

    @Test
    void agifyHandlesMissingAge() {
        api.respondWith(200, "{\"name\":\"zzz\",\"age\":null,\"count\":0}");

        AgifyResult r = client().agify("zzz");

        assertTrue(r.getAge().isEmpty());
    }

    // ---------------- nationalize ----------------

    @Test
    void nationalizeParsesCountriesAndTopCountry() {
        api.respondWith(200, "{\"name\":\"peter\",\"country\":["
                + "{\"country_id\":\"UA\",\"probability\":0.15},"
                + "{\"country_id\":\"IL\",\"probability\":0.10}]}");

        NationalizeResult r = client().nationalize("peter");

        assertEquals(2, r.getCountries().size());
        CountryPrediction top = r.getTopCountry().orElseThrow();
        assertEquals("UA", top.getCountryId());
        assertEquals(0.15, top.getProbability(), 1e-9);
    }

    @Test
    void nationalizeHandlesEmptyCountries() {
        api.respondWith(200, "{\"name\":\"zzz\",\"country\":[]}");

        NationalizeResult r = client().nationalize("zzz");

        assertTrue(r.getCountries().isEmpty());
        assertTrue(r.getTopCountry().isEmpty());
    }

    // ---------------- errors ----------------

    @Test
    void unauthorizedMapsToAuthException() {
        api.respondWith(401, "{\"error\":\"Invalid API key\"}");

        AuthException ex = assertThrows(AuthException.class, () -> clientWithKey("bad").genderize("peter"));
        assertEquals(401, ex.getStatusCode());
        assertEquals("Invalid API key", ex.getMessage());
    }

    @Test
    void paymentRequiredMapsToSubscriptionException() {
        api.respondWith(402, "{\"error\":\"Subscription is not active\"}");

        SubscriptionException ex =
                assertThrows(SubscriptionException.class, () -> clientWithKey("k").agify("peter"));
        assertEquals(402, ex.getStatusCode());
    }

    @Test
    void unprocessableMapsToValidationException() {
        api.respondWith(422, "{\"error\":\"Missing 'name' parameter\"}");

        assertThrows(ValidationException.class, () -> client().genderize("peter"));
    }

    @Test
    void tooManyRequestsMapsToRateLimitExceptionWithReset() {
        api.header("X-Rate-Reset", "1800")
                .respondWith(429, "{\"error\":\"Request limit reached\"}");

        RateLimitException ex =
                assertThrows(RateLimitException.class, () -> client().genderize("peter"));
        assertEquals(429, ex.getStatusCode());
        assertEquals(1800, ex.getResetSeconds());
    }

    @Test
    void unexpectedStatusMapsToGenericApiException() {
        api.respondWith(503, "{\"error\":\"Service unavailable\"}");

        DemografixApiException ex =
                assertThrows(DemografixApiException.class, () -> client().genderize("peter"));
        assertEquals(503, ex.getStatusCode());
        assertEquals("Service unavailable", ex.getMessage());
    }

    @Test
    void malformedJsonMapsToTransportException() {
        api.respondWith(200, "this is not json");

        assertThrows(TransportException.class, () -> client().genderize("peter"));
    }
}
