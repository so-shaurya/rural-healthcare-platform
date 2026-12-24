package org.sih.healthcare;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@SpringBootApplication
@EnableJpaAuditing
public class SihHealthcareApplication {
    public static void main(String[] args) {
        SpringApplication.run(SihHealthcareApplication.class, args);
    }
}
