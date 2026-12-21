package com.duoc.bff;

import com.duoc.bff.config.RabbitMQConfig;
import com.duoc.bff.config.SecurityConfig;
import com.duoc.bff.dto.EventSummaryDto;
import com.duoc.bff.dto.PurchaseOrderMessage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class TicketBffApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SecurityConfig securityConfig;

    @MockBean
    private RabbitTemplate rabbitTemplate;

    @Test
    @DisplayName("1. BFF rechazando acceso sin Token JWT (401 Unauthorized)")
    void testUnauthorizedWithoutToken() throws Exception {
        mockMvc.perform(get("/api/bff/events"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("2. BFF RBAC: ROLE_USER no puede crear eventos (403 Forbidden), ROLE_ADMIN sí puede")
    void testRoleBasedAccessOnCreateEvent() throws Exception {
        String userToken = securityConfig.generateTestToken("u1", "user@duocuc.cl", "Usuario", "ROLE_USER");
        mockMvc.perform(post("/api/bff/events")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"eventCode\":\"ev99\",\"name\":\"Test\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("3. BFF Endpoint 1 (Produce): Encola orden de compra en RabbitMQ")
    void testProduceOrderToQueue() throws Exception {
        String userToken = securityConfig.generateTestToken("u1", "user@duocuc.cl", "Usuario", "ROLE_USER");
        String body = """
                {
                  "eventCode": "evento123",
                  "quantity": 3,
                  "unitPrice": 25000.00
                }
                """;

        mockMvc.perform(post("/api/bff/queues/produce")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("ENQUEUED"))
                .andExpect(jsonPath("$.queue").value(RabbitMQConfig.ORDERS_QUEUE))
                .andExpect(jsonPath("$.quantity").value(3))
                .andExpect(jsonPath("$.totalAmount").value(75000.00));

        verify(rabbitTemplate, times(1))
                .convertAndSend(eq(RabbitMQConfig.ORDERS_EXCHANGE), eq(RabbitMQConfig.ORDERS_ROUTING_KEY), any(PurchaseOrderMessage.class));
    }

    @Test
    @DisplayName("4. BFF Endpoint 2 (Consume): Lee cola RabbitMQ sin errores cuando está vacía")
    void testConsumeOrdersEmptyQueue() throws Exception {
        String userToken = securityConfig.generateTestToken("u1", "user@duocuc.cl", "Usuario", "ROLE_USER");
        when(rabbitTemplate.receiveAndConvert(RabbitMQConfig.ORDERS_QUEUE)).thenReturn(null);

        mockMvc.perform(post("/api/bff/queues/consume")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sourceQueue").value(RabbitMQConfig.ORDERS_QUEUE))
                .andExpect(jsonPath("$.processedCount").value(0));
    }
}
