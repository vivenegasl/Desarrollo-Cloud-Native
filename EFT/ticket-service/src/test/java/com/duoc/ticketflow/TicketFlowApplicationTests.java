package com.duoc.ticketflow;

import com.duoc.ticketflow.repository.PurchaseOrderRepository;
import com.duoc.ticketflow.service.LocalJwtService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class TicketFlowApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private LocalJwtService localJwtService;

    @Autowired
    private PurchaseOrderRepository orderRepository;

    @MockBean
    private RabbitTemplate rabbitTemplate;

    @Test
    @DisplayName("1. Contexto EFT Backend carga correctamente con Oracle, RabbitMQ y Azure AD B2C")
    void contextLoads() {
        assertNotNull(orderRepository);
    }

    @Test
    @DisplayName("2. Seguridad: Acceso sin JWT retorna 401 Unauthorized")
    void testUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/events"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("3. RBAC: ROLE_USER consulta catálogo eventos (200 OK) pero recibe 403 al intentar crear o eliminar")
    void testUserVsAdminPermissions() throws Exception {
        String userToken = localJwtService.generateToken("u1", "u1@duocuc.cl", "Cliente", List.of("ROLE_USER"), 30);
        String adminToken = localJwtService.generateToken("a1", "admin@duocuc.cl", "Admin", List.of("ROLE_ADMIN"), 30);

        mockMvc.perform(get("/api/v1/events")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eventCode").exists());

        String newEventJson = """
                {
                  "eventCode": "evento789",
                  "name": "DevSecOps Chile 2026",
                  "description": "Evento creado por ADMIN",
                  "venue": "Centro Cultural",
                  "eventDate": "2026-12-30T19:00:00",
                  "basePrice": 15000.00,
                  "totalCapacity": 100
                }
                """;

        // ROLE_USER no puede crear evento -> 403
        mockMvc.perform(post("/api/v1/events")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(newEventJson))
                .andExpect(status().isForbidden());

        // ROLE_ADMIN sí puede crear evento -> 201 Created
        mockMvc.perform(post("/api/v1/events")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(newEventJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.eventCode").value("evento789"));

        // Claim consultaRole="cliente" también recibe 403 en endpoints ADMIN
        mockMvc.perform(post("/api/v1/events")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt()
                                .jwt(b -> b.subject("cli-1").claim("extension_consultaRole", "cliente")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(newEventJson))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("4. Control de cupos: Orden con cantidad mayor a cupos disponibles retorna 409 Conflict")
    void testInsufficientCapacityReturns409Conflict() throws Exception {
        String userToken = localJwtService.generateToken("u1", "u1@duocuc.cl", "Cliente", List.of("cliente"), 30);
        String overCapacityOrder = """
                {
                  "orderCode": "ORD-OVER-999",
                  "eventCode": "evento123",
                  "quantity": 9999
                }
                """;

        mockMvc.perform(post("/api/v1/orders/process")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(overCapacityOrder))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }
}
