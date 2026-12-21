package com.duoc.ticketflow.service;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Service;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.*;

@Service
public class LocalJwtService {

    private static final Logger log = LoggerFactory.getLogger(LocalJwtService.class);

    @Value("${app.security.azure-ad.tenant-id:common}")
    private String tenantId;

    @Value("${app.security.azure-ad.client-id:ticketflow-client}")
    private String clientId;

    private RSAKey rsaJwk;
    private RSAPublicKey publicKey;
    private RSAPrivateKey privateKey;
    private JwtDecoder localJwtDecoder;

    @PostConstruct
    public void init() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            KeyPair keyPair = generator.generateKeyPair();
            this.publicKey = (RSAPublicKey) keyPair.getPublic();
            this.privateKey = (RSAPrivateKey) keyPair.getPrivate();

            this.rsaJwk = new RSAKey.Builder(publicKey)
                    .privateKey(privateKey)
                    .keyID(UUID.randomUUID().toString())
                    .build();

            this.localJwtDecoder = NimbusJwtDecoder.withPublicKey(publicKey).build();
            log.info("LocalJwtService inicializado con par de claves RSA (2048 bits) para pruebas y perfil local.");
        } catch (Exception e) {
            log.error("Error al inicializar par de claves RSA para pruebas locales: {}", e.getMessage(), e);
        }
    }

    public String generateToken(String subject, String email, String name, List<String> roles, int validMinutes) {
        try {
            Instant now = Instant.now();
            Instant expiration = now.plusSeconds((long) validMinutes * 60);

            String issuer = "https://login.microsoftonline.com/" + tenantId + "/v2.0";

            JWTClaimsSet claimsSet = new JWTClaimsSet.Builder()
                    .subject(subject != null ? subject : "usr-" + UUID.randomUUID().toString().substring(0, 8))
                    .issuer(issuer)
                    .audience(clientId)
                    .claim("email", email != null ? email : "usuario.demo@duocuc.cl")
                    .claim("name", name != null ? name : "Usuario Cloud Native")
                    .claim("roles", roles != null && !roles.isEmpty() ? roles : List.of("Tickets.Admin", "Tickets.ReadWrite"))
                    .claim("tid", tenantId)
                    .issueTime(Date.from(now))
                    .expirationTime(Date.from(expiration))
                    .jwtID(UUID.randomUUID().toString())
                    .build();

            SignedJWT signedJWT = new SignedJWT(
                    new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(rsaJwk.getKeyID()).build(),
                    claimsSet
            );

            signedJWT.sign(new RSASSASigner(privateKey));
            return signedJWT.serialize();
        } catch (Exception e) {
            throw new RuntimeException("Error al generar token JWT simulado: " + e.getMessage(), e);
        }
    }

    public Jwt decodeLocalToken(String token) throws JwtException {
        if (localJwtDecoder == null) {
            throw new JwtException("Decodificador local no inicializado");
        }
        return localJwtDecoder.decode(token);
    }

    public RSAPublicKey getPublicKey() {
        return publicKey;
    }
}
