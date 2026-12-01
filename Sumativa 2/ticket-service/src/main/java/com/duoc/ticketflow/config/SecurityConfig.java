package com.duoc.ticketflow.config;

import com.duoc.ticketflow.exception.CustomAccessDeniedHandler;
import com.duoc.ticketflow.exception.CustomAuthenticationEntryPoint;
import com.duoc.ticketflow.service.LocalJwtService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    private final CustomAuthenticationEntryPoint authenticationEntryPoint;
    private final CustomAccessDeniedHandler accessDeniedHandler;
    private final Environment environment;

    @Value("${app.security.azure-ad.jwk-set-uri:https://login.microsoftonline.com/common/discovery/v2.0/keys}")
    private String jwkSetUri;

    @Value("${app.security.azure-ad.tenant-id:common}")
    private String tenantId;

    public SecurityConfig(CustomAuthenticationEntryPoint authenticationEntryPoint,
                          CustomAccessDeniedHandler accessDeniedHandler,
                          Environment environment) {
        this.authenticationEntryPoint = authenticationEntryPoint;
        this.accessDeniedHandler = accessDeniedHandler;
        this.environment = environment;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtDecoder jwtDecoder) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .headers(headers -> headers.frameOptions(HeadersConfigurer.FrameOptionsConfig::disable)) // Para consola H2 local
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                )
                .authorizeHttpRequests(auth -> auth
                        // Endpoints Públicos (Health, Swagger/OpenAPI y Auth Mock para pruebas)
                        .requestMatchers(
                                "/actuator/health",
                                "/actuator/info",
                                "/actuator/metrics",
                                "/v3/api-docs/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/api-docs/**",
                                "/api/v1/auth/mock-token",
                                "/h2-console/**",
                                "/error"
                        ).permitAll()
                        // Todos los endpoints de la API de negocio requieren autenticación obligatoria
                        .requestMatchers("/api/v1/tickets/**").authenticated()
                        .requestMatchers("/api/v1/events/**").authenticated()
                        .requestMatchers("/api/v1/auth/me").authenticated()
                        .anyRequest().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.decoder(jwtDecoder))
                        .authenticationEntryPoint(authenticationEntryPoint)
                );

        return http.build();
    }

    @Bean
    public JwtDecoder jwtDecoder(LocalJwtService localJwtService) {
        // Construir decodificador oficial de Azure AD usando el JWKS endpoint de Microsoft Entra ID
        NimbusJwtDecoder azureDecoder = null;
        try {
            String resolvedJwkSetUri = jwkSetUri;
            if (resolvedJwkSetUri.contains("{tenant_id}")) {
                resolvedJwkSetUri = resolvedJwkSetUri.replace("{tenant_id}", tenantId);
            }
            azureDecoder = NimbusJwtDecoder.withJwkSetUri(resolvedJwkSetUri).build();
            log.info("Decodificador JWT de Azure AD configurado con JWKS URI: {}", resolvedJwkSetUri);
        } catch (Exception e) {
            log.warn("No se pudo inicializar JwtDecoder con Azure AD JWKS URI ({}), se utilizará modo de respaldo: {}", jwkSetUri, e.getMessage());
        }

        final NimbusJwtDecoder finalAzureDecoder = azureDecoder;

        // Decodificador Dual: Intenta primero con Azure AD real (Microsoft Entra ID), y respalda con clave local RSA para tests/offline
        return new JwtDecoder() {
            @Override
            public Jwt decode(String token) throws JwtException {
                // 1. Intentar validar con Azure AD (Producción / Azure for Students)
                if (finalAzureDecoder != null) {
                    try {
                        return finalAzureDecoder.decode(token);
                    } catch (Exception e) {
                        log.debug("Token no validado por Azure AD ({}), intentando con decodificador local...", e.getMessage());
                    }
                }

                // 2. Intentar validar con LocalJwtService (Desarrollo / Tests / Mocks locales)
                try {
                    return localJwtService.decodeLocalToken(token);
                } catch (Exception ex) {
                    log.error("Fallo de validación de token JWT: {}", ex.getMessage());
                    throw new JwtException("Token JWT inválido o no reconocido por Azure AD ni por el proveedor local: " + ex.getMessage(), ex);
                }
            }
        };
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of("*"));
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
        configuration.setAllowedHeaders(Arrays.asList("Authorization", "Content-Type", "X-Requested-With", "Accept", "Origin", "Access-Control-Request-Method", "Access-Control-Request-Headers"));
        configuration.setExposedHeaders(Arrays.asList("Content-Disposition", "X-Ticket-Code", "X-S3-Key", "Authorization"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
