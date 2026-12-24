package org.sih.healthcare.security;

import java.util.List;
import org.sih.healthcare.config.SecurityProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
public class SecurityConfig {
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
    @Bean AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception { return config.getAuthenticationManager(); }
    @Bean DaoAuthenticationProvider authenticationProvider(ApplicationUserDetailsService users, PasswordEncoder encoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(encoder);
        provider.setUserDetailsService(users);
        return provider;
    }
    @Bean SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwtService, UserDetailsService userDetailsService,
                                                   DaoAuthenticationProvider provider, RestSecurityHandlers handlers) throws Exception {
        JwtAuthenticationFilter jwtFilter = new JwtAuthenticationFilter(jwtService, userDetailsService);
        return http.csrf(csrf -> csrf.disable()).cors(cors -> {}).sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authenticationProvider(provider).exceptionHandling(ex -> ex.authenticationEntryPoint(handlers).accessDeniedHandler(handlers))
                .authorizeHttpRequests(auth -> auth.requestMatchers("/api/auth/register", "/api/auth/login", "/actuator/health", "/actuator/health/**", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers("/api/auth/me").authenticated()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/v1/patients/**").hasAnyRole("ASHA", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/triage/**").hasAnyRole("ASHA", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/condition/**").hasAnyRole("ASHA", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/special/**").hasAnyRole("ASHA", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/doctor-review/**").hasAnyRole("DOCTOR", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/referral/**").hasAnyRole("DOCTOR", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/treatment/**", "/api/followup/**").hasAnyRole("DOCTOR", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/condition/**").hasAnyRole("ASHA", "DOCTOR", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/special-queue").hasAnyRole("ASHA", "DOCTOR", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/worklists/triage", "/api/v1/worklists/condition").hasAnyRole("ASHA", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/worklists/doctor-review", "/api/v1/worklists/referral").hasAnyRole("DOCTOR", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/v1/patients/*/encounters").hasAnyRole("ASHA", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/encounters/**").hasAnyRole("ASHA", "DOCTOR", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/worklists/**", "/api/v1/dashboard/**").hasAnyRole("ASHA", "DOCTOR", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/patients/**").hasAnyRole("ASHA", "DOCTOR", "ADMIN")
                        .anyRequest().authenticated())
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class).build();
    }
    @Bean CorsConfigurationSource corsConfigurationSource(SecurityProperties properties) {
        CorsConfiguration cors = new CorsConfiguration();
        List<String> origins = properties.cors().allowedOrigins() == null ? List.of() :
                properties.cors().allowedOrigins().stream().map(String::trim).filter(s -> !s.isEmpty()).toList();
        cors.setAllowedOrigins(origins);
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        cors.setExposedHeaders(List.of("Authorization"));
        cors.setAllowCredentials(false);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource(); source.registerCorsConfiguration("/**", cors); return source;
    }
}
