package com.duoc.ticketflow.controller;

import com.duoc.ticketflow.service.LocalJwtService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Autenticación IDaaS (Azure AD)", description = "Endpoints para verificación de identidad JWT, extracción de claims y emisión de tokens para pruebas locales")
public class AuthTestController {

    private final LocalJwtService localJwtService;

    public AuthTestController(LocalJwtService localJwtService) {
        this.localJwtService = localJwtService;
    }

    @GetMapping("/me")
    @Operation(summary = "Verificar identidad del Token JWT (Azure AD)", description = "Extrae y retorna los claims criptográficos contenidos en el token Bearer JWT validado por Spring Security.")
    @ApiResponse(responseCode = "200", description = "Token JWT válido y autenticado correctamente")
    @ApiResponse(responseCode = "401", description = "Token JWT ausente, expirado o con firma no válida")
    public ResponseEntity<Map<String, Object>> getCurrentUser(@AuthenticationPrincipal Jwt jwt) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("authenticated", true);
        response.put("subject", jwt.getSubject());
        response.put("issuer", jwt.getIssuer() != null ? jwt.getIssuer().toString() : "N/A");
        response.put("audience", jwt.getAudience());
        response.put("issuedAt", jwt.getIssuedAt());
        response.put("expiresAt", jwt.getExpiresAt());
        response.put("tenantId", jwt.getClaimAsString("tid"));
        response.put("userEmail", jwt.getClaimAsString("email") != null ? jwt.getClaimAsString("email") : jwt.getClaimAsString("preferred_username"));
        response.put("userName", jwt.getClaimAsString("name"));
        response.put("roles", jwt.getClaim("roles"));
        response.put("allClaims", jwt.getClaims());
        response.put("message", "Acceso autorizado: Token JWT verificado exitosamente mediante Spring Security y Azure AD IDaaS.");

        return ResponseEntity.ok(response);
    }

    @PostMapping("/mock-token")
    @Operation(summary = "Generar Token JWT para pruebas locales", description = "Genera un token JWT firmado criptográficamente con el par de claves RSA local para pruebas inmediatas en Postman.")
    public ResponseEntity<Map<String, Object>> generateMockToken(
            @RequestParam(defaultValue = "victor.lind@duocuc.cl") String email,
            @RequestParam(defaultValue = "Víctor Lind") String name,
            @RequestParam(defaultValue = "usr-duoc-101") String subject,
            @RequestParam(defaultValue = "60") int validMinutes) {

        String token = localJwtService.generateToken(subject, email, name, List.of("Tickets.Admin", "Tickets.ReadWrite"), validMinutes);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("access_token", token);
        response.put("token_type", "Bearer");
        response.put("expires_in", validMinutes * 60);
        response.put("subject", subject);
        response.put("email", email);
        response.put("note", "Utilice este token en la cabecera 'Authorization: Bearer <access_token>' para autenticar las peticiones.");

        return ResponseEntity.ok(response);
    }
}
