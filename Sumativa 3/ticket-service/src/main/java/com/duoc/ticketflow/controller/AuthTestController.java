package com.duoc.ticketflow.controller;

import com.duoc.ticketflow.service.LocalJwtService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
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
@RequestMapping("/api/v1/auth")
@Tag(name = "Autenticación IDaaS & Roles RBAC", description = "Verificación de identidad JWT (Azure AD B2C), extracción de roles RBAC y emisor de pruebas")
public class AuthTestController {

    private final LocalJwtService localJwtService;

    public AuthTestController(LocalJwtService localJwtService) {
        this.localJwtService = localJwtService;
    }

    @GetMapping("/me")
    @Operation(summary = "Verificar identidad y roles del Token JWT", description = "Retorna claims del token y los roles RBAC asignados (ROLE_DOWNLOAD o ROLE_ADMIN).")
    @ApiResponse(responseCode = "200", description = "Token JWT válido")
    public ResponseEntity<Map<String, Object>> getCurrentUser(@AuthenticationPrincipal Jwt jwt, Authentication authentication) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("authenticated", true);
        response.put("subject", jwt.getSubject());
        response.put("issuer", jwt.getIssuer() != null ? jwt.getIssuer().toString() : "N/A");
        response.put("audience", jwt.getAudience());
        response.put("expiresAt", jwt.getExpiresAt());
        response.put("authorities", authentication != null
                ? authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList()
                : List.of());
        response.put("allClaims", jwt.getClaims());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/mock-token")
    @Operation(summary = "Generar Token JWT con rol específico (ROLE_DOWNLOAD o ROLE_ADMIN)",
            description = "Emite un JWT firmado con RSA local asignando el rol indicado (DOWNLOAD o ADMIN) para pruebas RBAC.")
    public ResponseEntity<Map<String, Object>> generateMockToken(
            @RequestParam(defaultValue = "victor.lind@duocuc.cl") String email,
            @RequestParam(defaultValue = "Victor Lind") String name,
            @RequestParam(defaultValue = "usr-duoc-101") String subject,
            @RequestParam(defaultValue = "ROLE_ADMIN") String role,
            @RequestParam(defaultValue = "60") int validMinutes) {

        String token = localJwtService.generateToken(subject, email, name, List.of(role), validMinutes);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("access_token", token);
        response.put("token_type", "Bearer");
        response.put("assigned_role", role);
        response.put("expires_in", validMinutes * 60);
        response.put("subject", subject);
        response.put("email", email);
        return ResponseEntity.ok(response);
    }
}
