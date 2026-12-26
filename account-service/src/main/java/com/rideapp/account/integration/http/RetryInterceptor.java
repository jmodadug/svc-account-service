package com.rideapp.account.integration.http;

import com.rideapp.account.config.HttpClientProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

import java.io.IOException;
import java.time.Duration;
import java.util.Set;

/**
 * Retries GET calls when the other service is briefly unavailable (connection error, 502, 503, 504).
 * Never retries POST, PUT, PATCH or DELETE: repeating them could book a ride or charge a card twice.
 */
@Slf4j
class RetryInterceptor implements ClientHttpRequestInterceptor {

    private static final Set<Integer> RETRY_STATUSES = Set.of(502, 503, 504);

    private final HttpClientProperties.Retry retry;

    RetryInterceptor(HttpClientProperties.Retry retry) {
        this.retry = retry;
    }

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
            throws IOException {
        if (request.getMethod() != HttpMethod.GET || retry.maxAttempts() <= 1) {
            return execution.execute(request, body);
        }
        Duration wait = retry.backoff();
        for (int attempt = 1; ; attempt++) {
            boolean last = attempt >= retry.maxAttempts();
            try {
                ClientHttpResponse response = execution.execute(request, body);
                if (last || !RETRY_STATUSES.contains(response.getStatusCode().value())) {
                    return response;
                }
                response.close();
            } catch (IOException e) {
                if (last) {
                    throw e;
                }
            }
            log.info("Retrying GET {}{} (try {} of {})", request.getURI().getHost(), request.getURI().getPath(),
                    attempt + 1, retry.maxAttempts());
            sleep(wait);
            wait = wait.multipliedBy(2);
        }
    }

    private static void sleep(Duration wait) throws IOException {
        try {
            Thread.sleep(wait);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while waiting to retry", e);
        }
    }
}
