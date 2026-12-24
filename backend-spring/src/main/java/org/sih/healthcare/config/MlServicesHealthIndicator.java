package org.sih.healthcare.config;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Reports wrapper reachability only; it never calls clinical inference. */
@Component("mlServices")
public class MlServicesHealthIndicator implements HealthIndicator {
    private final MlProperties properties;
    public MlServicesHealthIndicator(MlProperties properties) { this.properties = properties; }
    @Override public Health health() {
        Map<String, Object> details = new LinkedHashMap<>();
        boolean triage = reachable(properties.triageServiceUrl());
        boolean referral = reachable(properties.referralServiceUrl());
        details.put("triage", triage ? "UP" : "DOWN"); details.put("referral", referral ? "UP" : "DOWN");
        return triage && referral ? Health.up().withDetails(details).build() : Health.down().withDetails(details).build();
    }
    private boolean reachable(String baseUrl) {
        try { SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory(); factory.setConnectTimeout(properties.connectTimeoutMs()); factory.setReadTimeout(properties.connectTimeoutMs()); RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build().get().uri("/health").retrieve().toBodilessEntity(); return true; }
        catch (Exception ignored) { return false; }
    }
}
