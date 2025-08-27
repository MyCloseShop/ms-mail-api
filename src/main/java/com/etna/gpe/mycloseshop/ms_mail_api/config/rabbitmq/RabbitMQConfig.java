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

    @Value("${rabbitmq.queues.appointmentPaid}")
    private String appointmentPaidQueue;

    @Value("${rabbitmq.exchanges.user}")
    private String userExchange;

    @Value("${rabbitmq.queues.user.sent.info}")
    private String userSentInfoQueue;

    @Value("${rabbitmq.queues.user.get.info}")
    private String userGetInfoQueue;

    @Value("${rabbitmq.queues.mailSent}")
    private String mailSentQueue;

    @Value("${rabbitmq.routing-keys.appointmentCreated}")
    private String appointmentCreatedRoutingKey;

    @Value("${rabbitmq.routing-keys.mailSent}")
    private String mailSentRoutingKey;

    @Value("${rabbitmq.routing-keys.userSentInfo}")
    private String userSentInfoRoutingKey;

    @Value("${rabbitmq.routing-keys.get.info}")
    private String userGetInfoRoutingKey;

    @Bean
    public TopicExchange appointmentExchange() {
        return new TopicExchange(appointmentExchange);
    }

    @Bean
    public TopicExchange userExchange() {
        return new TopicExchange(userExchange);
    }

    @Bean
    public Queue appointmentCreatedQueue() {
        return new Queue(appointmentCreatedQueue);
    }

    @Bean
    public Queue appointmentPaidQueue() {
        return new Queue(appointmentPaidQueue);
    }

    @Bean
    public Queue mailSentQueue() {
        return new Queue(mailSentQueue);
    }

    @Bean
    public Queue userSentInfoQueue() {
        return new Queue(userSentInfoQueue);
    }

    @Bean
    public Queue userGetInfoQueue() {
        return new Queue(userGetInfoQueue);
    }

    @Bean
    public Binding bindAppointmentCreatedQueue(TopicExchange appointmentExchange, Queue appointmentCreatedQueue) {
        return BindingBuilder.bind(appointmentCreatedQueue).to(appointmentExchange).with(appointmentCreatedRoutingKey);
    }

    @Bean
    public Binding bindAppointmentPaidQueue(TopicExchange appointmentExchange, Queue appointmentPaidQueue) {
        return BindingBuilder.bind(appointmentPaidQueue).to(appointmentExchange).with("appointments.paid");
    }

    @Bean
    public Binding bindMailSentQueue(TopicExchange appointmentExchange, Queue mailSentQueue) {
        return BindingBuilder.bind(mailSentQueue).to(appointmentExchange).with(mailSentRoutingKey);
    }

    @Bean
    public Binding bindUserSentInfoQueue(TopicExchange userExchange, Queue userSentInfoQueue) {
        return BindingBuilder.bind(userSentInfoQueue).to(userExchange).with(userSentInfoRoutingKey);
    }

    @Bean
    public Binding bindUserGetInfoQueue(TopicExchange userExchange, Queue userGetInfoQueue) {
        return BindingBuilder.bind(userGetInfoQueue).to(userExchange).with(userGetInfoRoutingKey);
    }

    @Bean
    public Jackson2JsonMessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
