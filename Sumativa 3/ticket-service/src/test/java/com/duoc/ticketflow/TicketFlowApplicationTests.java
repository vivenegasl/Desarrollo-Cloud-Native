package com.duoc.ticketflow;

import com.duoc.ticketflow.config.RabbitMQConfig;
import com.duoc.ticketflow.dto.TicketQueueMessage;
import com.duoc.ticketflow.model.Ticket;
import com.duoc.ticketflow.model.TicketCategory;
import com.duoc.ticketflow.repository.TicketQueueRecordRepository;
import com.duoc.ticketflow.service.LocalJwtService;
import com.duoc.ticketflow.service.PdfGeneratorService;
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

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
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
    private LocalJwtService localJwtService;

    @Autowired
    private PdfGeneratorService pdfGeneratorService;

    @Autowired
    private TicketQueueRecordRepository queueRecordRepository;

    @MockBean
    private RabbitTemplate rabbitTemplate;

    @Test
    @DisplayName("1. Contexto Sumativa 3 carga con RabbitMQ, Spring Security RBAC, Azure AD B2C y Oracle Driver")
    void contextLoads() {
        assertNotNull(pdfGeneratorService);
        assertNotNull(queueRecordRepository);
    }

    @Test
    @DisplayName("2. Seguridad: Petición sin Token JWT rechazada con 401 Unauthorized")
    void testUnauthenticatedRejected() throws Exception {
        mockMvc.perform(get("/api/v1/tickets"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @DisplayName("3. RBAC Rol 1 (DOWNLOAD): Tiene acceso a descarga y 403 Forbidden en resto de endpoints")
    void testRoleDownloadAccessControl() throws Exception {
        String downloadToken = localJwtService.generateToken(
                "usr-dl", "dl@duocuc.cl", "Usuario Descarga", List.of("ROLE_DOWNLOAD"), 30);

        // Rol DOWNLOAD intenta consultar estadísticas -> 403 Forbidden
        mockMvc.perform(get("/api/v1/events/evento123/stats")
                        .header("Authorization", "Bearer " + downloadToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // Rol DOWNLOAD intenta consumir cola -> 403 Forbidden
        mockMvc.perform(post("/api/v1/queue/consume")
                        .header("Authorization", "Bearer " + downloadToken))
                .andExpect(status().isForbidden());

        // Rol DOWNLOAD consulta /api/v1/auth/me -> 200 OK y verifica ROLE_DOWNLOAD extraído por JwtAuthenticationConverter
        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + downloadToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authorities[0]").value("ROLE_DOWNLOAD"));
    }

    @Test
    @DisplayName("4. RBAC Rol 2 (ADMIN): Puede usar endpoints administrativos y recibe 403 en endpoints exclusivos de descarga")
    void testRoleAdminAccessControl() throws Exception {
        String adminToken = localJwtService.generateToken(
                "usr-admin", "admin@duocuc.cl", "Usuario Admin", List.of("ROLE_ADMIN"), 30);

        // Rol ADMIN consulta eventos y estadísticas -> 200 OK
        mockMvc.perform(get("/api/v1/events/evento123/stats")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eventCode").value("evento123"));

        // Rol ADMIN intenta usar endpoint exclusivo de descarga -> 403 Forbidden
        mockMvc.perform(get("/api/v1/tickets/1/download")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("5. RabbitMQ Cola 1 -> Consumo hacia tabla distinta TICKET_QUEUE_CONSUMED_S3")
    void testConsumeQueue1ToOracleTable() throws Exception {
        String adminToken = localJwtService.generateToken(
                "usr-admin", "admin@duocuc.cl", "Usuario Admin", List.of("ROLE_ADMIN"), 30);

        TicketQueueMessage msg = new TicketQueueMessage();
        msg.setTicketCode("TCK-Q1TEST");
        msg.setEventCode("evento123");
        msg.setUserId("usr-victor");
        msg.setAttendeeName("Victor Lind");
        msg.setAttendeeEmail("victor@duocuc.cl");
        msg.setOperationType("TICKET_GENERATED");

        when(rabbitTemplate.receiveAndConvert(RabbitMQConfig.TICKETS_QUEUE))
                .thenReturn(msg)
                .thenReturn(null);

        mockMvc.perform(post("/api/v1/queue/consume")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.consumedCount").value(1))
                .andExpect(jsonPath("$.targetDatabaseTable").value("TICKET_QUEUE_CONSUMED_S3"));

        assertTrue(queueRecordRepository.existsByMessageId(msg.getMessageId()));
    }

    @Test
    @DisplayName("6. RabbitMQ Enrutamiento de Fallos hacia Cola 2 (tickets.error.queue)")
    void testSendFailedMessageToErrorQueue() throws Exception {
        String adminToken = localJwtService.generateToken(
                "usr-admin", "admin@duocuc.cl", "Usuario Admin", List.of("ROLE_ADMIN"), 30);

        String payload = """
                {
                  "ticketCode": "TCK-ERR01",
                  "eventCode": "evento123",
                  "userId": "usr-fail",
                  "simulateError": true
                }
                """;

        mockMvc.perform(post("/api/v1/queue/send")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString(RabbitMQConfig.ERROR_QUEUE)));

        verify(rabbitTemplate, times(1))
                .convertAndSend(eq(RabbitMQConfig.ERROR_EXCHANGE), eq(RabbitMQConfig.ERROR_ROUTING_KEY), any(TicketQueueMessage.class));
    }

    @Test
    @DisplayName("7. Generación de PDF de ticket con OpenPDF y código QR")
    void testPdfGeneration() {
        Ticket ticket = new Ticket(
                "TCK-S3TEST", "evento123", "usr-test", "Victor Lind",
                "victor@duocuc.cl", "VIP-01", TicketCategory.VIP,
                new BigDecimal("25000.00"), "/tmp/test.pdf", "evento123/usr-test/TCK-S3TEST.pdf", "bucket"
        );
        byte[] pdf = pdfGeneratorService.generateTicketPdf(ticket, "Evento", "Duoc", "20/12/2026 18:00");
        assertNotNull(pdf);
        assertEquals("%PDF", new String(pdf, 0, 4));
    }
}
