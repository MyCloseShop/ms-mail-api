package com.etna.gpe.mycloseshop.ms_mail_api.config.rabbitmq;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {
    @Bean
    public TopicExchange appointmentExchange() {
        return new TopicExchange("appointments.exchange");
    }

    @Bean
    public Queue appointmentCreatedQueue() {
        return new Queue("appointments.created");
    }

    @Bean
    public Queue mailSentQueue() {
        return new Queue("mail.sent");
    }

    @Bean
    public Binding bindAppointmentCreatedQueue(TopicExchange exchange, @Qualifier("appointmentCreatedQueue") Queue queue) {
        return BindingBuilder.bind(queue).to(exchange).with("appointments.created");
    }

    @Bean
    public Binding bindMailSentQueue(TopicExchange exchange, @Qualifier("mailSentQueue") Queue queue) {
        return BindingBuilder.bind(queue).to(exchange).with("mail.sent");
    }
}
