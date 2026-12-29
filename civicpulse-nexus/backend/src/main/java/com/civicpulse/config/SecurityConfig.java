
package com.civicpulse.config;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@Profile("!test")
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    JwtDecoder jwtDecoder(
            @Value("${KEYCLOAK_JWK_SET_URI:http://localhost:8180/realms/civicpulse/protocol/openid-connect/certs}") String jwkSetUri,
            @Value("${KEYCLOAK_ISSUER_URI:http://localhost:8180/realms/civicpulse}") String issuerUri,
            @Value("${KEYCLOAK_AUDIENCE:}") String audience) {

        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();

        OAuth2TokenValidator<Jwt> timestampValidator = JwtValidators.createDefault();

        if (!issuerUri.isBlank()) {
            timestampValidator = JwtValidators.createDefaultWithIssuer(issuerUri);
        }

        if (!audience.isBlank()) {
            OAuth2TokenValidator<Jwt> audienceValidator =
                    new JwtClaimValidator<Object>(
                            "aud",
                            aud -> aud instanceof Collection<?> values
                                    ? values.stream().anyMatch(value ->
                                            audience.equals(String.valueOf(value)))
                                    : audience.equals(String.valueOf(aud)));

            timestampValidator = new DelegatingOAuth2TokenValidator<>(
                    timestampValidator, audienceValidator);
        }

        decoder.setJwtValidator(timestampValidator);
        return decoder;
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();

        configuration.setAllowedOrigins(List.of("http://localhost:5173"));
        configuration.setAllowedMethods(List.of(
                "GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of(
                "Authorization", "Content-Type", "Accept"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .cors(Customizer.withDefaults())
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/certificates/verify/**").permitAll()
                .requestMatchers("/api/**").authenticated()
                .anyRequest().permitAll())
            .oauth2ResourceServer(oauth -> oauth.jwt(jwt ->
                jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())));

        return http.build();
    }

    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setPrincipalClaimName("preferred_username");
        converter.setJwtGrantedAuthoritiesConverter(new KeycloakRoleConverter());
        return converter;
    }

    static class KeycloakRoleConverter
            implements Converter<Jwt, Collection<GrantedAuthority>> {

        @Override
        public Collection<GrantedAuthority> convert(Jwt jwt) {
            Set<GrantedAuthority> authorities = new HashSet<>();

            Map<String, Object> realmAccess = jwt.getClaim("realm_access");

            if (realmAccess != null) {
                Object roles = realmAccess.get("roles");

                if (roles instanceof Collection<?> values) {
                    values.forEach(role -> addRole(authorities, role.toString()));
                }
            }

            for (String claim : List.of("role", "roles")) {
                Object value = jwt.getClaim(claim);

                if (value instanceof Collection<?> values) {
                    values.forEach(role -> addRole(authorities, role.toString()));
                } else if (value instanceof String role) {
                    addRole(authorities, role);
                }
            }

            return authorities;
        }

        private void addRole(Set<GrantedAuthority> authorities, String role) {
            String normalized = role.toUpperCase();

            authorities.add(new SimpleGrantedAuthority(
                    normalized.startsWith("ROLE_") ? normalized : "ROLE_" + normalized));
        }
    }
}
