package com.duoc.ticketflow.messaging;

import com.duoc.ticketflow.config.RabbitMQConfig;
import com.duoc.ticketflow.dto.TicketQueueMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class TicketQueueProducer {

    private static final Logger log = LoggerFactory.getLogger(TicketQueueProducer.class);

    private final RabbitTemplate rabbitTemplate;

    public TicketQueueProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    /**
     * Envía el mensaje del ticket a la Cola 1 (tickets.queue).
     * Si ocurre un error o se solicita fallo controlado, enruta automáticamente a la Cola 2 (tickets.error.queue).
     */
    public String sendToMainQueue(TicketQueueMessage message) {
        try {
            if (message.isSimulateError()) {
                throw new RuntimeException("Fallo simulado en procesamiento de ticket: enviando mensaje a Cola 2 (Errores/DLQ)");
            }
            rabbitTemplate.convertAndSend(RabbitMQConfig.TICKETS_EXCHANGE, RabbitMQConfig.TICKETS_ROUTING_KEY, message);
            log.info("[RabbitMQ -> Cola 1 ({})] Mensaje {} encolado para ticket {}",
                    RabbitMQConfig.TICKETS_QUEUE, message.getMessageId(), message.getTicketCode());
            return RabbitMQConfig.TICKETS_QUEUE;
        } catch (Exception ex) {
            log.warn("[RabbitMQ -> Fallback Cola 2] Error enviando/procesando {} en Cola 1: {}. Enrutando a Cola 2 ({})",
                    message.getTicketCode(), ex.getMessage(), RabbitMQConfig.ERROR_QUEUE);
            message.setErrorDetail(ex.getMessage());
            sendToErrorQueue(message);
            return RabbitMQConfig.ERROR_QUEUE;
        }
    }

    /**
     * Envía explícitamente un mensaje fallido a la Cola 2 (tickets.error.queue).
     */
    public void sendToErrorQueue(TicketQueueMessage message) {
        try {
            rabbitTemplate.convertAndSend(RabbitMQConfig.ERROR_EXCHANGE, RabbitMQConfig.ERROR_ROUTING_KEY, message);
            log.info("[RabbitMQ -> Cola 2 ({})] Mensaje de error {} almacenado para ticket {}",
                    RabbitMQConfig.ERROR_QUEUE, message.getMessageId(), message.getTicketCode());
        } catch (Exception ex) {
            log.error("[RabbitMQ] No se pudo conectar al broker RabbitMQ al enviar a {}: {}",
                    RabbitMQConfig.ERROR_QUEUE, ex.getMessage());
        }
    }
}
