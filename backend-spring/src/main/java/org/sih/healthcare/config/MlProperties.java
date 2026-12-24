package org.sih.healthcare.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Configuration placeholders only; frozen Python assets are not invoked in this phase. */
@ConfigurationProperties(prefix = "sih.ml")
public record MlProperties(String triageServiceUrl, String referralServiceUrl, String conditionServiceUrl, int connectTimeoutMs, int readTimeoutMs) {
}
