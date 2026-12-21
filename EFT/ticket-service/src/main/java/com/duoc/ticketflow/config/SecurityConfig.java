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
                        .requestMatchers("/api/v1/auth/me").authenticated()
                        // Gestión administrativa: crear eventos, eliminar tickets, ver estadísticas
                        .requestMatchers(HttpMethod.POST, "/api/v1/events").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/tickets/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/events/*/stats").hasRole("ADMIN")
                        // Descarga, consulta de eventos y procesamiento de compras/colas: usuarios autenticados (USER/ADMIN/DOWNLOAD)
                        .requestMatchers("/api/v1/events/**").hasAnyRole("ADMIN", "USER", "DOWNLOAD")
                        .requestMatchers("/api/v1/orders/**").hasAnyRole("ADMIN", "USER")
                        .requestMatchers("/api/v1/tickets/**").hasAnyRole("ADMIN", "USER", "DOWNLOAD")
                        .requestMatchers("/api/v1/queue/**").hasAnyRole("ADMIN", "USER")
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

    @Bean
    public Converter<Jwt, AbstractAuthenticationToken> jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Set<GrantedAuthority> authorities = new LinkedHashSet<>();
            extractRolesFromClaimValue(jwt.getClaim("roles"), authorities);
            extractRolesFromClaimValue(jwt.getClaim("role"), authorities);
            extractRolesFromClaimValue(jwt.getClaim("jobTitle"), authorities);
            extractRolesFromClaimValue(jwt.getClaim("consultaRole"), authorities);

            for (Map.Entry<String, Object> entry : jwt.getClaims().entrySet()) {
                String key = entry.getKey().toLowerCase(Locale.ROOT);
                if (key.equals("extension_role") || key.equals("extension_roles") || key.equals("extension_consultarole")
                        || (key.startsWith("extension_") && (key.endsWith("_role") || key.endsWith("_roles") || key.endsWith("_consultarole")))) {
                    extractRolesFromClaimValue(entry.getValue(), authorities);
                }
            }

            if (authorities.isEmpty()) {
                authorities.add(new SimpleGrantedAuthority("ROLE_USER"));
            }
            return authorities;
        });
        return converter;
    }

    private void extractRolesFromClaimValue(Object claimValue, Set<GrantedAuthority> authorities) {
        if (claimValue == null) return;
        if (claimValue instanceof Collection<?> list) {
            list.forEach(item -> addNormalizedRole(String.valueOf(item), authorities));
        } else {
            for (String part : String.valueOf(claimValue).split("[,\\s]+")) {
                addNormalizedRole(part, authorities);
            }
        }
    }

    private void addNormalizedRole(String rawRole, Set<GrantedAuthority> authorities) {
        if (rawRole == null || rawRole.isBlank()) return;
        String clean = rawRole.trim().toUpperCase(Locale.ROOT);
        if (clean.contains("ADMIN") || clean.contains("OPERATOR")) {
            authorities.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
        } else if (clean.contains("DOWNLOAD")) {
            authorities.add(new SimpleGrantedAuthority("ROLE_DOWNLOAD"));
        } else if (clean.contains("CLIENT") || clean.contains("CUSTOMER") || clean.equals("USER") || clean.equals("ROLE_USER")) {
            authorities.add(new SimpleGrantedAuthority("ROLE_USER"));
        } else {
            authorities.add(new SimpleGrantedAuthority(clean.startsWith("ROLE_") ? clean : "ROLE_" + clean));
        }
    }

    @Bean
    public JwtDecoder jwtDecoder(LocalJwtService localJwtService) {
        NimbusJwtDecoder azureDecoder = null;
        try {
            String resolvedJwkSetUri = jwkSetUri.contains("{tenant_id}") ? jwkSetUri.replace("{tenant_id}", tenantId) : jwkSetUri;
            azureDecoder = NimbusJwtDecoder.withJwkSetUri(resolvedJwkSetUri).build();
        } catch (Exception e) {
            log.warn("Usando decodificador local fallback: {}", e.getMessage());
        }
        final NimbusJwtDecoder finalAzureDecoder = azureDecoder;
        return token -> {
            if (finalAzureDecoder != null) {
                try {
                    return finalAzureDecoder.decode(token);
                } catch (Exception ignored) {
                }
            }
            try {
                return localJwtService.decodeLocalToken(token);
            } catch (Exception ex) {
                throw new JwtException("Token JWT inválido: " + ex.getMessage(), ex);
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
