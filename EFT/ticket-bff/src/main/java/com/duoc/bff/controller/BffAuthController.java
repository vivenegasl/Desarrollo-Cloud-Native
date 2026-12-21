package com.duoc.bff.controller;

import com.duoc.bff.config.SecurityConfig;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/bff/auth")
@Tag(name = "BFF - Autenticación Azure AD B2C", description = "Verificación de identidad para el Frontend y emisión de tokens de prueba con rol")
public class BffAuthController {

    private final SecurityConfig securityConfig;

    public BffAuthController(SecurityConfig securityConfig) {
        this.securityConfig = securityConfig;
    }

    @GetMapping("/me")
    @Operation(summary = "Obtener perfil y roles del usuario autenticado en el BFF")
    public ResponseEntity<Map<String, Object>> me(@AuthenticationPrincipal Jwt jwt, Authentication auth) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("authenticated", true);
        body.put("subject", jwt != null ? jwt.getSubject() : "N/A");
        body.put("name", jwt != null ? jwt.getClaimAsString("name") : "Usuario");
        body.put("email", jwt != null ? jwt.getClaimAsString("email") : "");
        body.put("roles", auth != null ? auth.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList() : List.of());
        return ResponseEntity.ok(body);
    }

    @PostMapping("/mock-token")
    @Operation(summary = "Generar token JWT local para pruebas rápidas en Postman")
    public ResponseEntity<Map<String, Object>> mockToken(
            @RequestParam(defaultValue = "usr-duoc-eft") String subject,
            @RequestParam(defaultValue = "victor.lind@duocuc.cl") String email,
            @RequestParam(defaultValue = "Victor Lind") String name,
            @RequestParam(defaultValue = "ROLE_ADMIN") String role) {
        String token = securityConfig.generateTestToken(subject, email, name, role);
        return ResponseEntity.ok(Map.of(
                "access_token", token,
                "token_type", "Bearer",
                "role", role
        ));
    }
}
