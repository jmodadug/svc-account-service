package com.rideapp.account.integration.http;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

import java.io.IOException;

/** One line per call to another service: method, host, path, status, time. No query strings or bodies. */
@Slf4j
class OutboundLoggingInterceptor implements ClientHttpRequestInterceptor {

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
            throws IOException {
        long start = System.nanoTime();
        String target = request.getMethod() + " " + request.getURI().getHost() + request.getURI().getPath();
        try {
            ClientHttpResponse response = execution.execute(request, body);
            log.info("Outbound {} -> {} in {} ms", target, response.getStatusCode().value(), elapsed(start));
            return response;
        } catch (IOException e) {
            log.warn("Outbound {} failed after {} ms: {}", target, elapsed(start), e.getClass().getSimpleName());
            throw e;
        }
    }

    private static long elapsed(long start) {
        return (System.nanoTime() - start) / 1_000_000;
    }
}
