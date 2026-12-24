package org.sih.healthcare.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({MlProperties.class, SecurityProperties.class})
public class ConfigurationPropertiesConfig {
}
