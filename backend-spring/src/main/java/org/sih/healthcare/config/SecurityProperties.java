package org.sih.healthcare.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "sih.security")
public record SecurityProperties(Jwt jwt, Cors cors) {
    public record Jwt(String secret, long expirationMs) { }
    public record Cors(List<String> allowedOrigins) { }
}
