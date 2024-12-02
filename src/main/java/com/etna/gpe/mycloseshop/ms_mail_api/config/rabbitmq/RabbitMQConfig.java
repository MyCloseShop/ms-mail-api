package com.etna.gpe.mycloseshop.ms_mail_api.config.rabbitmq;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    @Value("${rabbitmq.exchanges.appointment}")
    private String appointmentExchange;

    @Value("${rabbitmq.queues.appointmentCreated}")
    private String appointmentCreatedQueue;

    @Value("${rabbitmq.queues.mailSent}")
    private String mailSentQueue;

    @Value("${rabbitmq.routing-keys.appointmentCreated}")
    private String appointmentCreatedRoutingKey;

    @Value("${rabbitmq.routing-keys.mailSent}")
    private String mailSentRoutingKey;

    @Bean
    public TopicExchange appointmentExchange() {
        return new TopicExchange(appointmentExchange);
    }

    @Bean
    public Queue appointmentCreatedQueue() {
        return new Queue(appointmentCreatedQueue);
    }

    @Bean
    public Queue mailSentQueue() {
        return new Queue(mailSentQueue);
    }

    @Bean
    public Binding bindAppointmentCreatedQueue(TopicExchange exchange, Queue appointmentCreatedQueue) {
        return BindingBuilder.bind(appointmentCreatedQueue).to(exchange).with(appointmentCreatedRoutingKey);
    }

    @Bean
    public Binding bindMailSentQueue(TopicExchange exchange, Queue mailSentQueue) {
        return BindingBuilder.bind(mailSentQueue).to(exchange).with(mailSentRoutingKey);
    }

    @Bean
    public Jackson2JsonMessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
