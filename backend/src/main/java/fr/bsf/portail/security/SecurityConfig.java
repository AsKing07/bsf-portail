package fr.bsf.portail.security;

import fr.bsf.portail.api.ApiSecurityErrors;
import jakarta.servlet.DispatcherType;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.ObjectPostProcessor;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.util.StringUtils;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Sécurité de l'API : chaque appel porte un jeton d'accès de {@code bsf-auth}, sans session ni cookie (donc sans CSRF).
 *
 * <p>Ici, on vérifie <strong>qui</strong> appelle. <strong>Ce qu'il a le droit de faire</strong> s'écrit à côté du
 * code concerné : le rôle avec {@code @PreAuthorize} sur la route, le lien avec l'objet (son sujet, son équipe) dans
 * le service.
 */
@Configuration
@EnableMethodSecurity
class SecurityConfig {

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http, JwtDecoder decoder, ApiSecurityErrors errors) throws Exception {
        http.cors(Customizer.withDefaults())
                .authorizeHttpRequests((authorize) -> authorize
                        // Mise en forme d'une erreur déjà décidée, pas un accès : voir FallbackErrorController.
                        .dispatcherTypeMatchers(DispatcherType.ERROR)
                        .permitAll()
                        .requestMatchers("/api/v1/**")
                        .authenticated()
                        // Rien n'existe hors de /api/v1 : tout y est refusé, même à un utilisateur connecté.
                        .anyRequest()
                        .denyAll())
                .sessionManagement((session) -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf((csrf) -> csrf.disable())
                .oauth2ResourceServer((resourceServer) -> resourceServer
                        .jwt((jwt) -> jwt.decoder(decoder).jwtAuthenticationConverter(new BsfTokenConverter()))
                        .authenticationEntryPoint(errors)
                        .accessDeniedHandler(errors)
                        .withObjectPostProcessor(new ObjectPostProcessor<BearerTokenAuthenticationFilter>() {
                            @Override
                            public <O extends BearerTokenAuthenticationFilter> O postProcess(O filter) {
                                filter.setAuthenticationFailureHandler(errors);
                                return filter;
                            }
                        }))
                .exceptionHandling((exceptions) ->
                        exceptions.authenticationEntryPoint(errors).accessDeniedHandler(errors));
        return http.build();
    }

    /**
     * Règle du contrat (D-042) : signature, émetteur et expiration sont vérifiés, {@code aud} ne l'est pas. On refuse en
     * plus un {@code id_token}, signé par la même clé mais fait pour l'affichage (D-043) : seul un jeton d'accès porte
     * {@code scope}.
     */
    @Bean
    JwtDecoder jwtDecoder(
            @Value("${bsf.auth.issuer}") String issuer, @Value("${bsf.auth.jwks-url}") String configuredJwksUrl) {
        if (!StringUtils.hasText(issuer)) {
            throw new IllegalStateException("AUTH_ISSUER_URL est vide : indiquer dans .env l'adresse de bsf-auth"
                    + " (en local : http://localhost:9000).");
        }
        String jwksUrl = StringUtils.hasText(configuredJwksUrl) ? configuredJwksUrl : issuer + "/.well-known/jwks.json";
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwksUrl).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(issuer),
                new JwtClaimValidator<Object>("scope", (scope) -> scope != null)));
        return decoder;
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(@Value("${bsf.cors.allowed-origins}") List<String> origins) {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(origins);
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH"));
        cors.setAllowedHeaders(List.of(HttpHeaders.AUTHORIZATION, HttpHeaders.CONTENT_TYPE));
        cors.setExposedHeaders(List.of(HttpHeaders.LOCATION));
        cors.setAllowCredentials(false);
        cors.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", cors);
        return source;
    }
}
