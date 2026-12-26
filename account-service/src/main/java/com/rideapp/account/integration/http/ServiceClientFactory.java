package com.rideapp.account.integration.http;

import com.rideapp.account.config.HttpClientProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;

/**
 * The one way to call another RideApp service. Every client it builds has the timeouts from app.http-client,
 * passes the request id on (X-Request-Id), logs each call without personal data, and retries safe GET calls
 * when the other service is briefly down. Later it will also pass the user's token on.
 *
 * <pre>
 * RestClient trips = serviceClientFactory.create(serviceUrls.tripService());
 * TripResponse trip = trips.get().uri("/v1/trips/{id}", id).retrieve().body(TripResponse.class);
 * </pre>
 */
@Component
@RequiredArgsConstructor
public class ServiceClientFactory {

    private final HttpClientProperties properties;

    public RestClient create(String baseUrl) {
        return builder(baseUrl).build();
    }

    /** For tests and special cases that need to add to the standard setup. */
    public RestClient.Builder builder(String baseUrl) {
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(properties.connectTimeout()).build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.readTimeout());
        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                // order matters: id first, then one log line per call (including retries), retries last
                .requestInterceptor(new RequestIdForwardingInterceptor())
                .requestInterceptor(new OutboundLoggingInterceptor())
                .requestInterceptor(new RetryInterceptor(properties.retry()));
    }
}
