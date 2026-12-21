package com.duoc.bff.config;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import jakarta.annotation.PostConstruct;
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
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.client.RestClient;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.*;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    @Value("${app.security.azure-ad.jwk-set-uri:https://victorlindzay.b2clogin.com/victorlindzay.onmicrosoft.com/discovery/v2.0/keys?p=b2c_1_susi}")
    private String jwkSetUri;

    @Value("${app.security.azure-ad.tenant-id:1574b27f-a994-4597-80cc-40e9369e1921}")
    private String tenantId;

    @Value("${app.security.azure-ad.client-id:59dbb82f-4bd4-4230-a236-7613abcfdd45}")
    private String clientId;

    private RSAKey rsaJwk;
    private RSAPrivateKey privateKey;
    private JwtDecoder localDecoder;

    @PostConstruct
    public void initLocalKeys() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            KeyPair kp = generator.generateKeyPair();
            RSAPublicKey publicKey = (RSAPublicKey) kp.getPublic();
            this.privateKey = (RSAPrivateKey) kp.getPrivate();
            this.rsaJwk = new RSAKey.Builder(publicKey).privateKey(privateKey).keyID(UUID.randomUUID().toString()).build();
            this.localDecoder = NimbusJwtDecoder.withPublicKey(publicKey).build();
        } catch (Exception e) {
            log.warn("Error inicializando claves locales en BFF: {}", e.getMessage());
        }
    }

    public String generateTestToken(String subject, String email, String name, String role) {
        try {
            Instant now = Instant.now();
            JWTClaimsSet claims = new JWTClaimsSet.Builder()
                    .subject(subject)
                    .issuer("https://victorlindzay.b2clogin.com/" + tenantId + "/v2.0/")
                    .audience(clientId)
                    .claim("email", email)
                    .claim("name", name)
                    .claim("roles", List.of(role))
                    .issueTime(Date.from(now))
                    .expirationTime(Date.from(now.plusSeconds(3600)))
                    .build();
            SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(rsaJwk.getKeyID()).build(), claims);
            jwt.sign(new RSASSASigner(privateKey));
            return jwt.serialize();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtDecoder jwtDecoder) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/actuator/health",
                                "/actuator/info",
                                "/v3/api-docs/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/api-docs/**",
                                "/api/bff/auth/mock-token",
                                "/error"
                        ).permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/bff/events").hasRole("ADMIN")
                        .requestMatchers("/api/bff/**").hasAnyRole("ADMIN", "USER", "DOWNLOAD")
                        .anyRequest().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.decoder(jwtDecoder).jwtAuthenticationConverter(jwtAuthenticationConverter()))
                );
        return http.build();
    }

    @Bean
    public Converter<Jwt, AbstractAuthenticationToken> jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Set<GrantedAuthority> authorities = new LinkedHashSet<>();
            extractRoles(jwt.getClaim("roles"), authorities);
            extractRoles(jwt.getClaim("role"), authorities);
            extractRoles(jwt.getClaim("jobTitle"), authorities);
            extractRoles(jwt.getClaim("consultaRole"), authorities);
            for (Map.Entry<String, Object> entry : jwt.getClaims().entrySet()) {
                String k = entry.getKey().toLowerCase(Locale.ROOT);
                if (k.equals("extension_role") || k.equals("extension_roles") || k.equals("extension_consultarole")
                        || (k.startsWith("extension_") && (k.endsWith("_role") || k.endsWith("_roles") || k.endsWith("_consultarole")))) {
                    extractRoles(entry.getValue(), authorities);
                }
            }
            if (authorities.isEmpty()) {
                // Usuario autenticado válido de Azure AD B2C recibe ROLE_USER por defecto para comprar entradas
                authorities.add(new SimpleGrantedAuthority("ROLE_USER"));
            }
            return authorities;
        });
        return converter;
    }

    private void extractRoles(Object value, Set<GrantedAuthority> out) {
        if (value == null) return;
        if (value instanceof Collection<?> list) {
            list.forEach(item -> normalizeRole(String.valueOf(item), out));
        } else {
            for (String p : String.valueOf(value).split("[,\\s]+")) {
                normalizeRole(p, out);
            }
        }
    }

    private void normalizeRole(String raw, Set<GrantedAuthority> out) {
        if (raw == null || raw.isBlank()) return;
        String clean = raw.trim().toUpperCase(Locale.ROOT);
        if (clean.contains("ADMIN") || clean.contains("OPERATOR")) {
            out.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
        } else if (clean.contains("DOWNLOAD")) {
            out.add(new SimpleGrantedAuthority("ROLE_DOWNLOAD"));
        } else if (clean.contains("CLIENT") || clean.contains("CUSTOMER") || clean.equals("USER") || clean.equals("ROLE_USER")) {
            out.add(new SimpleGrantedAuthority("ROLE_USER"));
        } else {
            out.add(new SimpleGrantedAuthority(clean.startsWith("ROLE_") ? clean : "ROLE_" + clean));
        }
    }

    @Bean
    public JwtDecoder jwtDecoder() {
        NimbusJwtDecoder azureDecoder = null;
        try {
            azureDecoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
        } catch (Exception e) {
            log.warn("Fallback local JWT activo en BFF: {}", e.getMessage());
        }
        final NimbusJwtDecoder finalAzureDecoder = azureDecoder;
        return token -> {
            if (finalAzureDecoder != null) {
                try {
                    return finalAzureDecoder.decode(token);
                } catch (Exception ignored) {
                }
            }
            if (localDecoder != null) {
                try {
                    return localDecoder.decode(token);
                } catch (Exception ex) {
                    throw new JwtException("Token inválido en BFF: " + ex.getMessage(), ex);
                }
            }
            throw new JwtException("No se pudo validar token JWT");
        };
    }

    @Bean
    public RestClient restClient(@Value("${app.backend.url:http://localhost:8080}") String backendUrl) {
        return RestClient.builder().baseUrl(backendUrl).build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration cfg = new CorsConfiguration();
        cfg.setAllowedOrigins(List.of("*"));
        cfg.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        cfg.setAllowedHeaders(Arrays.asList("Authorization", "Content-Type", "Accept", "Origin"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cfg);
        return source;
    }
}
