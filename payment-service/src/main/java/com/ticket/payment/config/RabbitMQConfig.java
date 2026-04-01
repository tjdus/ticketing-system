package com.ticket.payment.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    // ── 결제 큐 ──────────────────────────────────────────────
    public static final String PAYMENT_EXCHANGE   = "payment.exchange";
    public static final String PAYMENT_QUEUE      = "payment.queue";
    public static final String PAYMENT_ROUTING_KEY = "payment";

    // ── 결제 DLQ ─────────────────────────────────────────────
    public static final String PAYMENT_DLQ_EXCHANGE    = "payment.dlq.exchange";
    public static final String PAYMENT_DLQ_QUEUE       = "payment.dlq";
    public static final String PAYMENT_DLQ_ROUTING_KEY = "payment.dlq";

    // ── 알림 큐 ──────────────────────────────────────────────
    public static final String NOTIFICATION_EXCHANGE    = "notification.exchange";
    public static final String NOTIFICATION_QUEUE       = "notification.queue";
    public static final String NOTIFICATION_ROUTING_KEY = "notification";

    // ── DLQ 설정 ─────────────────────────────────────────────
    @Bean
    public DirectExchange paymentDlqExchange() {
        return new DirectExchange(PAYMENT_DLQ_EXCHANGE);
    }

    @Bean
    public Queue paymentDlqQueue() {
        return QueueBuilder.durable(PAYMENT_DLQ_QUEUE).build();
    }

    @Bean
    public Binding paymentDlqBinding() {
        return BindingBuilder.bind(paymentDlqQueue()).to(paymentDlqExchange()).with(PAYMENT_DLQ_ROUTING_KEY);
    }

    // ── 결제 큐 설정 (DLQ 연결) ──────────────────────────────
    @Bean
    public DirectExchange paymentExchange() {
        return new DirectExchange(PAYMENT_EXCHANGE);
    }

    @Bean
    public Queue paymentQueue() {
        return QueueBuilder.durable(PAYMENT_QUEUE)
                .withArgument("x-dead-letter-exchange", PAYMENT_DLQ_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", PAYMENT_DLQ_ROUTING_KEY)
                .withArgument("x-message-ttl", 600000) // 10분 TTL
                .build();
    }

    @Bean
    public Binding paymentBinding() {
        return BindingBuilder.bind(paymentQueue()).to(paymentExchange()).with(PAYMENT_ROUTING_KEY);
    }

    // ── 알림 큐 설정 ──────────────────────────────────────────
    @Bean
    public DirectExchange notificationExchange() {
        return new DirectExchange(NOTIFICATION_EXCHANGE);
    }

    @Bean
    public Queue notificationQueue() {
        return QueueBuilder.durable(NOTIFICATION_QUEUE).build();
    }

    @Bean
    public Binding notificationBinding() {
        return BindingBuilder.bind(notificationQueue()).to(notificationExchange()).with(NOTIFICATION_ROUTING_KEY);
    }

    // ── 메시지 직렬화 (JSON) ──────────────────────────────────
    @Bean
    public Jackson2JsonMessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter());
        return template;
    }

    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(ConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(messageConverter());
        factory.setDefaultRequeueRejected(false); // 처리 실패 시 DLQ로
        return factory;
    }
}
