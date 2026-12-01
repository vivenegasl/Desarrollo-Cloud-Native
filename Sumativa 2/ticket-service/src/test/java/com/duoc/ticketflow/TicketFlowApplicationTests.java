package com.duoc.ticketflow;

import com.duoc.ticketflow.model.Ticket;
import com.duoc.ticketflow.model.TicketCategory;
import com.duoc.ticketflow.service.EfsStorageService;
import com.duoc.ticketflow.service.PdfGeneratorService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class TicketFlowApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PdfGeneratorService pdfGeneratorService;

    @Autowired
    private EfsStorageService efsStorageService;

    @Test
    @DisplayName("1. El contexto de Spring Boot carga exitosamente con Spring Security y Azure AD")
    void contextLoads() {
        assertNotNull(pdfGeneratorService);
        assertNotNull(efsStorageService);
    }

    @Test
    @DisplayName("2. Seguridad: Endpoint /actuator/health es público y responde 200 UP")
    void testPublicHealthEndpoint() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    @DisplayName("3. Seguridad: Petición a /api/v1/tickets sin Token JWT es rechazada con 401 Unauthorized")
    void testUnauthenticatedRequestIsRejected() throws Exception {
        mockMvc.perform(get("/api/v1/tickets"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    @DisplayName("4. Seguridad: Petición autenticada con JWT a /api/v1/auth/me valida identidad y claims")
    void testAuthenticatedMeEndpointWithJwt() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me")
                        .with(jwt().jwt(builder -> builder
                                .subject("usr-duoc-victor")
                                .claim("email", "victor.lind@duocuc.cl")
                                .claim("name", "Víctor Lind")
                                .claim("tid", "tenant-azure-students-1234")
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.subject").value("usr-duoc-victor"))
                .andExpect(jsonPath("$.userEmail").value("victor.lind@duocuc.cl"))
                .andExpect(jsonPath("$.tenantId").value("tenant-azure-students-1234"));
    }

    @Test
    @DisplayName("5. Endpoints: Petición autenticada lista catálogo de eventos")
    void testGetEventsAuthenticated() throws Exception {
        mockMvc.perform(get("/api/v1/events")
                        .with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    @DisplayName("6. Generación de PDF de ticket con OpenPDF y código QR ZXing")
    void testPdfGenerationWithQr() {
        Ticket ticket = new Ticket(
                "TCK-TEST01",
                "evento123",
                "usuarioX",
                "Victor Lind Test",
                "test@duocuc.cl",
                "VIP-01",
                TicketCategory.VIP,
                new BigDecimal("35000.00"),
                "/mnt/efs/tickets/evento123/usuarioX/TCK-TEST01.pdf",
                "evento123/usuarioX/TCK-TEST01.pdf",
                "test-bucket"
        );

        byte[] pdfBytes = pdfGeneratorService.generateTicketPdf(
                ticket,
                "Cloud Native Summit 2026",
                "Duoc UC - Auditorio Central",
                "20/11/2026 18:30"
        );

        assertNotNull(pdfBytes);
        assertTrue(pdfBytes.length > 500, "El PDF generado debe contener datos legibles");
        String header = new String(pdfBytes, 0, 4);
        assertEquals("%PDF", header, "El archivo debe iniciar con cabecera estándar %PDF");
    }

    @Test
    @DisplayName("7. Almacenamiento y ciclo de vida de archivos en almacenamiento local")
    void testStorageLifecycle() {
        String eventCode = "evento123";
        String userId = "usuarioX";
        String ticketCode = "TCK-UNIT-SEC";
        byte[] sampleData = "Contenido de prueba para almacenamiento".getBytes();

        Path savedPath = efsStorageService.saveTicketToEfs(eventCode, userId, ticketCode, sampleData);
        assertNotNull(savedPath);
        assertTrue(efsStorageService.existsInEfs(eventCode, userId, ticketCode));

        byte[] retrievedData = efsStorageService.readTicketFromEfs(eventCode, userId, ticketCode);
        assertArrayEquals(sampleData, retrievedData);

        boolean deleted = efsStorageService.deleteTicketFromEfs(eventCode, userId, ticketCode);
        assertTrue(deleted);
        assertFalse(efsStorageService.existsInEfs(eventCode, userId, ticketCode));
    }
}
