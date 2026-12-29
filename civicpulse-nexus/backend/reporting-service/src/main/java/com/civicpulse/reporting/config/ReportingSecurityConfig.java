package com.civicpulse.reporting.config;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class ReportingSecurityConfig {

    @Bean
    SecurityFilterChain reportingSecurityFilterChain(HttpSecurity http)
            throws Exception {

        http
            .cors(cors -> cors.configurationSource(reportingCorsConfigurationSource()))
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers("/api/**").authenticated()
                .anyRequest().permitAll()
            )
            .oauth2ResourceServer(oauth ->
                oauth.jwt(Customizer.withDefaults())
            );

        return http.build();
    }

    @Bean
    CorsConfigurationSource reportingCorsConfigurationSource() {

        CorsConfiguration cors = new CorsConfiguration();

        cors.setAllowedOriginPatterns(List.of(
            "http://localhost:5173",
            "http://127.0.0.1:5173"
        ));

        cors.setAllowedMethods(List.of(
            "GET",
            "POST",
            "OPTIONS"
        ));

        cors.setAllowedHeaders(List.of("*"));
        cors.setAllowCredentials(true);
        cors.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source =
            new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", cors);

        return source;
    }

    @Bean
    @Profile("!test")
    JwtDecoder reportingJwtDecoder(
            @Value("${KEYCLOAK_JWK_SET_URI:http://localhost:8180/realms/civicpulse/protocol/openid-connect/certs}")
            String jwkSetUri,

            @Value("${KEYCLOAK_ISSUER_URI:http://localhost:8180/realms/civicpulse}")
            String issuerUri,

            @Value("${KEYCLOAK_AUDIENCE:}")
            String audience) {

        NimbusJwtDecoder decoder =
            NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();

        OAuth2TokenValidator<Jwt> validator = issuerUri.isBlank()
            ? JwtValidators.createDefault()
            : JwtValidators.createDefaultWithIssuer(issuerUri);

        if (!audience.isBlank()) {

            OAuth2TokenValidator<Jwt> audienceValidator =
                new JwtClaimValidator<Object>("aud", value ->
                    value instanceof java.util.Collection<?> values
                        ? values.stream().anyMatch(item ->
                            audience.equals(String.valueOf(item)))
                        : audience.equals(String.valueOf(value))
                );

            validator = new DelegatingOAuth2TokenValidator<>(
                validator,
                audienceValidator
            );
        }

        decoder.setJwtValidator(validator);

        return decoder;
    }

    @Bean
    @Profile("test")
    JwtDecoder testJwtDecoder() {

        return token -> Jwt.withTokenValue(token)
            .header("alg", "none")
            .claim("sub", "reporting-test-user")
            .build();
    }
}