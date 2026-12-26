package com.rideapp.account.integration.http;

import com.rideapp.account.config.HttpClientProperties;
import com.rideapp.account.config.RequestLoggingFilter;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The standard client against a tiny real HTTP server: request id, retries, timeouts. */
class ServiceClientFactoryTest {

    private HttpServer server;
    private RestClient client;
    private final AtomicInteger flakyCalls = new AtomicInteger();

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/echo-request-id", exchange -> {
            String id = exchange.getRequestHeaders().getFirst("X-Request-Id");
            byte[] body = (id == null ? "none" : id).getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        // fails twice with 503, then works
        server.createContext("/flaky", exchange -> {
            int call = flakyCalls.incrementAndGet();
            byte[] body = "ok".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(call <= 2 ? 503 : 200, call <= 2 ? -1 : body.length);
            if (call > 2) {
                exchange.getResponseBody().write(body);
            }
            exchange.close();
        });
        server.createContext("/slow", exchange -> {
            try {
                Thread.sleep(1500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        server.start();
        HttpClientProperties props = new HttpClientProperties(Duration.ofSeconds(1), Duration.ofMillis(500),
                new HttpClientProperties.Retry(3, Duration.ofMillis(10)));
        client = new ServiceClientFactory(props).create("http://localhost:" + server.getAddress().getPort());
    }

    @AfterEach
    void stop() {
        server.stop(0);
        MDC.clear();
    }

    @Test
    void passesTheRequestIdOn() {
        MDC.put(RequestLoggingFilter.MDC_REQUEST_ID, "req-12345678");
        String seen = client.get().uri("/echo-request-id").retrieve().body(String.class);
        assertThat(seen).isEqualTo("req-12345678");
    }

    @Test
    void retriesGetWhenTheServiceIsBrieflyDown() {
        String body = client.get().uri("/flaky").retrieve().body(String.class);
        assertThat(body).isEqualTo("ok");
        assertThat(flakyCalls.get()).isEqualTo(3);
    }

    @Test
    void neverRetriesPost() {
        assertThatThrownBy(() -> client.post().uri("/flaky").retrieve().toBodilessEntity())
                .isInstanceOf(HttpServerErrorException.class);
        assertThat(flakyCalls.get()).isEqualTo(1);
    }

    @Test
    void stopsWaitingAfterTheReadTimeout() {
        assertThatThrownBy(() -> client.post().uri("/slow").retrieve().toBodilessEntity())
                .isInstanceOf(ResourceAccessException.class);
    }
}
