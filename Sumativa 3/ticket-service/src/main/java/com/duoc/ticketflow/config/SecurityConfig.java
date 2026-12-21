package com.duoc.ticketflow.config;

import com.duoc.ticketflow.exception.CustomAccessDeniedHandler;
import com.duoc.ticketflow.exception.CustomAuthenticationEntryPoint;
import com.duoc.ticketflow.service.LocalJwtService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.*;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    private final CustomAuthenticationEntryPoint authenticationEntryPoint;
    private final CustomAccessDeniedHandler accessDeniedHandler;

    @Value("${app.security.azure-ad.jwk-set-uri:https://victorlindzay.b2clogin.com/victorlindzay.onmicrosoft.com/discovery/v2.0/keys?p=b2c_1_susi}")
    private String jwkSetUri;

    @Value("${app.security.azure-ad.tenant-id:1574b27f-a994-4597-80cc-40e9369e1921}")
    private String tenantId;

    public SecurityConfig(CustomAuthenticationEntryPoint authenticationEntryPoint,
                          CustomAccessDeniedHandler accessDeniedHandler) {
        this.authenticationEntryPoint = authenticationEntryPoint;
        this.accessDeniedHandler = accessDeniedHandler;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtDecoder jwtDecoder) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .headers(headers -> headers.frameOptions(HeadersConfigurer.FrameOptionsConfig::disable))
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                )
                .authorizeHttpRequests(auth -> auth
                        // Endpoints públicos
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
                        // Endpoint para inspeccionar identidad JWT (cualquier rol autenticado)
                        .requestMatchers("/api/v1/auth/me").authenticated()
                        // ROL 1 (DOWNLOAD): Exclusivo para descargar tickets y URLs prefirmadas
                        .requestMatchers(HttpMethod.GET,
                                "/api/v1/tickets/*/download",
                                "/api/v1/tickets/download/**",
                                "/api/v1/tickets/*/presigned-url"
                        ).hasRole("DOWNLOAD")
                        // ROL 2 (ADMIN): Acceso al resto de endpoints (generar, subir S3, modificar, eliminar, eventos, stats y colas)
                        .requestMatchers("/api/v1/tickets/**").hasRole("ADMIN")
                        .requestMatchers("/api/v1/events/**").hasRole("ADMIN")
                        .requestMatchers("/api/v1/queue/**").hasRole("ADMIN")
                        .anyRequest().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt
                                .decoder(jwtDecoder)
                                .jwtAuthenticationConverter(jwtAuthenticationConverter()))
                        .authenticationEntryPoint(authenticationEntryPoint)
                );

        return http.build();
    }

    /**
     * Extrae roles de forma flexible desde tokens emitidos por Azure AD B2C (atributos personalizados
     * extension_<appId>_Role, extension_Role, claim roles/role o scopes scp) y tokens locales.
     */
    @Bean
    public Converter<Jwt, AbstractAuthenticationToken> jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Set<GrantedAuthority> authorities = new LinkedHashSet<>();

            // 1. Buscar en claim estándar "roles" o "role"
            extractRolesFromClaimValue(jwt.getClaim("roles"), authorities);
            extractRolesFromClaimValue(jwt.getClaim("role"), authorities);

            // 2. Buscar en atributos personalizados de Azure AD B2C (ej. extension_<id>_Role, extension_Role)
            for (Map.Entry<String, Object> entry : jwt.getClaims().entrySet()) {
                String key = entry.getKey();
                if (key.equalsIgnoreCase("extension_Role")
                        || key.equalsIgnoreCase("extension_Roles")
                        || (key.startsWith("extension_") && key.toLowerCase().endsWith("_role"))
                        || (key.startsWith("extension_") && key.toLowerCase().endsWith("_roles"))) {
                    extractRolesFromClaimValue(entry.getValue(), authorities);
                }
            }

            // 3. Fallback opcional desde scopes "scp"
            Object scp = jwt.getClaim("scp");
            if (scp instanceof String scpStr) {
                for (String token : scpStr.split("[,\\s]+")) {
                    if (token.equalsIgnoreCase("Tickets.Download")) {
                        authorities.add(new SimpleGrantedAuthority("ROLE_DOWNLOAD"));
                    } else if (token.equalsIgnoreCase("Tickets.Admin")) {
                        authorities.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
                    }
                }
            }

            log.debug("Authorities extraídas del JWT [sub={}]: {}", jwt.getSubject(), authorities);
            return authorities;
        });
        return converter;
    }

    private void extractRolesFromClaimValue(Object claimValue, Set<GrantedAuthority> authorities) {
        if (claimValue == null) {
            return;
        }
        if (claimValue instanceof Collection<?> list) {
            for (Object item : list) {
                addNormalizedRole(String.valueOf(item), authorities);
            }
        } else if (claimValue instanceof String str) {
            for (String part : str.split("[,\\s]+")) {
                addNormalizedRole(part, authorities);
            }
        }
    }

    private void addNormalizedRole(String rawRole, Set<GrantedAuthority> authorities) {
        if (rawRole == null || rawRole.isBlank()) {
            return;
        }
        String clean = rawRole.trim().toUpperCase(Locale.ROOT);
        if (clean.contains("DOWNLOAD")) {
            authorities.add(new SimpleGrantedAuthority("ROLE_DOWNLOAD"));
        } else if (clean.contains("ADMIN") || clean.contains("OPERATOR")) {
            authorities.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
        } else {
            String prefixed = clean.startsWith("ROLE_") ? clean : "ROLE_" + clean;
            authorities.add(new SimpleGrantedAuthority(prefixed));
        }
    }

    @Bean
    public JwtDecoder jwtDecoder(LocalJwtService localJwtService) {
        NimbusJwtDecoder azureDecoder = null;
        try {
            String resolvedJwkSetUri = jwkSetUri;
            if (resolvedJwkSetUri.contains("{tenant_id}")) {
                resolvedJwkSetUri = resolvedJwkSetUri.replace("{tenant_id}", tenantId);
            }
            azureDecoder = NimbusJwtDecoder.withJwkSetUri(resolvedJwkSetUri).build();
            log.info("Decodificador JWT de Azure AD B2C configurado con JWKS URI: {}", resolvedJwkSetUri);
        } catch (Exception e) {
            log.warn("No se pudo inicializar JwtDecoder con Azure AD B2C JWKS URI ({}): {}", jwkSetUri, e.getMessage());
        }

        final NimbusJwtDecoder finalAzureDecoder = azureDecoder;

        return token -> {
            if (finalAzureDecoder != null) {
                try {
                    return finalAzureDecoder.decode(token);
                } catch (Exception e) {
                    log.debug("Token no validado por Azure AD B2C ({}), intentando con decodificador local...", e.getMessage());
                }
            }
            try {
                return localJwtService.decodeLocalToken(token);
            } catch (Exception ex) {
                throw new JwtException("Token JWT inválido o no reconocido por Azure AD B2C ni proveedor local: " + ex.getMessage(), ex);
            }
        };
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of("*"));
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
        configuration.setAllowedHeaders(Arrays.asList("Authorization", "Content-Type", "X-Requested-With", "Accept", "Origin"));
        configuration.setExposedHeaders(Arrays.asList("Content-Disposition", "X-Ticket-Code", "X-S3-Key", "Authorization"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
