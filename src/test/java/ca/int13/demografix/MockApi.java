package ca.int13.demografix;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A tiny in-process HTTP server used to drive the client in tests without touching the
 * network. It records the last request it received and replays a single canned response.
 */
final class MockApi implements AutoCloseable {

    private final HttpServer server;

    private volatile int status = 200;
    private volatile String responseBody = "{}";
    private final Map<String, String> responseHeaders = new LinkedHashMap<>();

    private volatile String lastMethod;
    private volatile String lastPath;
    private volatile String lastRawQuery;
    private volatile String lastUserAgent;
    private volatile String lastAccept;

    MockApi() {
        try {
            server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        } catch (IOException e) {
            throw new IllegalStateException("Could not start mock server", e);
        }
        server.createContext("/", this::handle);
        server.setExecutor(null);
        server.start();
    }

    private void handle(HttpExchange exchange) throws IOException {
        lastMethod = exchange.getRequestMethod();
        lastPath = exchange.getRequestURI().getPath();
        lastRawQuery = exchange.getRequestURI().getRawQuery();
        lastUserAgent = exchange.getRequestHeaders().getFirst("User-Agent");
        lastAccept = exchange.getRequestHeaders().getFirst("Accept");

        exchange.getRequestBody().readAllBytes();

        byte[] payload = responseBody.getBytes(StandardCharsets.UTF_8);
        responseHeaders.forEach((k, v) -> exchange.getResponseHeaders().add(k, v));
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, payload.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(payload);
        }
    }

    MockApi respondWith(int status, String body) {
        this.status = status;
        this.responseBody = body;
        return this;
    }

    MockApi header(String name, String value) {
        responseHeaders.put(name, value);
        return this;
    }

    String baseUrl() {
        return "http://localhost:" + server.getAddress().getPort();
    }

    String lastMethod() {
        return lastMethod;
    }

    String lastPath() {
        return lastPath;
    }

    String lastRawQuery() {
        return lastRawQuery;
    }

    String lastUserAgent() {
        return lastUserAgent;
    }

    String lastAccept() {
        return lastAccept;
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
