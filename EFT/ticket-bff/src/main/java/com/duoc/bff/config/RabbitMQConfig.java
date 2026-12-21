package com.duoc.bff.config;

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

    // Cola principal de órdenes de compra de entradas orquestada por el BFF
    public static final String ORDERS_EXCHANGE = "eft.orders.exchange";
    public static final String ORDERS_QUEUE = "eft.orders.queue";
    public static final String ORDERS_ROUTING_KEY = "eft.orders.routing.key";

    // Cola de errores (DLQ)
    public static final String ORDERS_DLX = "eft.orders.dlx";
    public static final String ORDERS_ERROR_QUEUE = "eft.orders.error.queue";
    public static final String ORDERS_ERROR_ROUTING_KEY = "eft.orders.error.key";

    @Bean
    public DirectExchange ordersExchange() {
        return new DirectExchange(ORDERS_EXCHANGE, true, false);
    }

    @Bean
    public DirectExchange ordersDlx() {
        return new DirectExchange(ORDERS_DLX, true, false);
    }

    @Bean
    public Queue ordersQueue() {
        return QueueBuilder.durable(ORDERS_QUEUE)
                .withArgument("x-dead-letter-exchange", ORDERS_DLX)
                .withArgument("x-dead-letter-routing-key", ORDERS_ERROR_ROUTING_KEY)
                .build();
    }

    @Bean
    public Queue ordersErrorQueue() {
        return QueueBuilder.durable(ORDERS_ERROR_QUEUE).build();
    }

    @Bean
    public Binding ordersBinding(Queue ordersQueue, DirectExchange ordersExchange) {
        return BindingBuilder.bind(ordersQueue).to(ordersExchange).with(ORDERS_ROUTING_KEY);
    }

    @Bean
    public Binding ordersErrorBinding(Queue ordersErrorQueue, DirectExchange ordersDlx) {
        return BindingBuilder.bind(ordersErrorQueue).to(ordersDlx).with(ORDERS_ERROR_ROUTING_KEY);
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
