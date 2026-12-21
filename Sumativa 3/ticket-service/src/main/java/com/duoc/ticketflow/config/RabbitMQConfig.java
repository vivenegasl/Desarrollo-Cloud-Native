package com.duoc.ticketflow.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    // Cola 1: Cola principal de procesamiento de tickets
    public static final String TICKETS_EXCHANGE = "tickets.exchange";
    public static final String TICKETS_QUEUE = "tickets.queue";
    public static final String TICKETS_ROUTING_KEY = "tickets.routing.key";

    // Cola 2: Cola de errores / Dead Letter Queue (DLQ)
    public static final String ERROR_EXCHANGE = "tickets.dlx.exchange";
    public static final String ERROR_QUEUE = "tickets.error.queue";
    public static final String ERROR_ROUTING_KEY = "tickets.error.routing.key";

    @Bean
    public DirectExchange ticketsExchange() {
        return new DirectExchange(TICKETS_EXCHANGE, true, false);
    }

    @Bean
    public DirectExchange errorExchange() {
        return new DirectExchange(ERROR_EXCHANGE, true, false);
    }

    @Bean
    public Queue ticketsQueue() {
        return QueueBuilder.durable(TICKETS_QUEUE)
                .withArgument("x-dead-letter-exchange", ERROR_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", ERROR_ROUTING_KEY)
                .build();
    }

    @Bean
    public Queue errorQueue() {
        return QueueBuilder.durable(ERROR_QUEUE).build();
    }

    @Bean
    public Binding ticketsBinding(Queue ticketsQueue, DirectExchange ticketsExchange) {
        return BindingBuilder.bind(ticketsQueue).to(ticketsExchange).with(TICKETS_ROUTING_KEY);
    }

    @Bean
    public Binding errorBinding(Queue errorQueue, DirectExchange errorExchange) {
        return BindingBuilder.bind(errorQueue).to(errorExchange).with(ERROR_ROUTING_KEY);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return new Jackson2JsonMessageConverter(mapper);
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory, MessageConverter jsonMessageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter);
        return template;
    }
}
