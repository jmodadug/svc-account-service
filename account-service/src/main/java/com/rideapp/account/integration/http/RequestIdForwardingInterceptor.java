package com.rideapp.account.integration.http;

import com.rideapp.account.config.RequestLoggingFilter;
import com.rideapp.account.constants.ApiPaths;
import org.slf4j.MDC;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

import java.io.IOException;

/** Sends the current request id on, so the other service's log lines match ours. */
class RequestIdForwardingInterceptor implements ClientHttpRequestInterceptor {

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
            throws IOException {
        String requestId = MDC.get(RequestLoggingFilter.MDC_REQUEST_ID);
        if (requestId != null && request.getHeaders().getFirst(ApiPaths.REQUEST_ID_HEADER) == null) {
            request.getHeaders().set(ApiPaths.REQUEST_ID_HEADER, requestId);
        }
        return execution.execute(request, body);
    }
}
