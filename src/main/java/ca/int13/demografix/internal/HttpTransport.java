package ca.int13.demografix.internal;

import ca.int13.demografix.exception.AuthException;
import ca.int13.demografix.exception.DemografixApiException;
import ca.int13.demografix.exception.RateLimitException;
import ca.int13.demografix.exception.SubscriptionException;
import ca.int13.demografix.exception.TransportException;
import ca.int13.demografix.exception.ValidationException;
import ca.int13.demografix.model.Quota;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

/**
 * Handles the mechanics shared by all three Demografix services: building the request URL
 * (single and batch), sending it, reading the quota headers, and mapping non-success status
 * codes onto the typed exception hierarchy.
 *
 * <p>This is an internal collaborator of the client and not part of the public API.
 */
public final class HttpTransport {

    private final HttpClient httpClient;
    private final String apiKey;
    private final String userAgent;
    private final Duration requestTimeout;

    public HttpTransport(HttpClient httpClient, String apiKey, String userAgent, Duration requestTimeout) {
        this.httpClient = httpClient;
        this.apiKey = apiKey;
        this.userAgent = userAgent;
        this.requestTimeout = requestTimeout;
    }

    /**
     * Sends a GET request to {@code baseUrl} for one or more names.
     *
     * @param baseUrl   service base URL, e.g. {@code https://api.genderize.io}
     * @param names     one name (single request) or several (batch request via {@code name[]})
     * @param countryId optional ISO 3166-1 alpha-2 code to localise the prediction; {@code null} to omit
     * @return the response body and quota
     * @throws DemografixApiException on a non-success status code
     * @throws TransportException     on a network/timeout failure
     */
    public RawResponse fetch(String baseUrl, List<String> names, String countryId) {
        URI uri = buildUri(baseUrl, names, countryId);
        HttpRequest request = HttpRequest.newBuilder(uri)
                .GET()
                .timeout(requestTimeout)
                .header("Accept", "application/json")
                .header("User-Agent", userAgent)
                .build();

        HttpResponse<String> response;
        try {
            response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new TransportException("Network error calling " + uri, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new TransportException("Request to " + uri + " was interrupted", e);
        }

        Quota quota = parseQuota(response);
        int status = response.statusCode();
        if (status >= 200 && status < 300) {
            return new RawResponse(response.body(), quota);
        }
        throw mapError(status, response.body(), quota);
    }

    private URI buildUri(String baseUrl, List<String> names, String countryId) {
        StringBuilder query = new StringBuilder();
        boolean batch = names.size() > 1;
        for (String name : names) {
            append(query, batch ? "name[]" : "name", name);
        }
        if (countryId != null && !countryId.isBlank()) {
            append(query, "country_id", countryId);
        }
        if (apiKey != null && !apiKey.isBlank()) {
            append(query, "apikey", apiKey);
        }
        String base = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        return URI.create(base + "?" + query);
    }

    private static void append(StringBuilder query, String key, String value) {
        if (query.length() > 0) {
            query.append('&');
        }
        query.append(URLEncoder.encode(key, StandardCharsets.UTF_8))
                .append('=')
                .append(URLEncoder.encode(value, StandardCharsets.UTF_8));
    }

    private Quota parseQuota(HttpResponse<String> response) {
        Integer limit = headerInt(response, "X-Rate-Limit-Limit");
        Integer remaining = headerInt(response, "X-Rate-Limit-Remaining");
        Integer reset = headerInt(response, "X-Rate-Reset");
        if (reset == null) {
            reset = headerInt(response, "X-Rate-Limit-Reset");
        }
        return new Quota(limit, remaining, reset);
    }

    private static Integer headerInt(HttpResponse<String> response, String header) {
        Optional<String> value = response.headers().firstValue(header);
        if (value.isEmpty()) {
            return null;
        }
        try {
            return Integer.valueOf(value.get().trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private DemografixApiException mapError(int status, String body, Quota quota) {
        String message = extractErrorMessage(body, status);
        switch (status) {
            case 401:
                return new AuthException(message);
            case 402:
                return new SubscriptionException(message);
            case 422:
                return new ValidationException(message);
            case 429:
                return new RateLimitException(message, quota.getResetSeconds().orElse(null));
            default:
                return new DemografixApiException(status, message);
        }
    }

    /** Pulls the {@code error} field from a {@code {"error": "..."}} body, falling back to a generic message. */
    private static String extractErrorMessage(String body, int status) {
        if (body != null && !body.isBlank()) {
            try {
                JsonElement parsed = JsonParser.parseString(body);
                if (parsed.isJsonObject()) {
                    JsonObject obj = parsed.getAsJsonObject();
                    if (obj.has("error") && obj.get("error").isJsonPrimitive()) {
                        String error = obj.get("error").getAsString();
                        if (!error.isBlank()) {
                            return error;
                        }
                    }
                }
            } catch (JsonSyntaxException ignored) {
                // fall through to the generic message
            }
        }
        return "Request failed with HTTP status " + status;
    }
}
