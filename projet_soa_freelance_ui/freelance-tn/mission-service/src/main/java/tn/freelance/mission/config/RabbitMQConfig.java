package tn.freelance.mission.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String MISSION_EXCHANGE  = "freelance.missions";
    public static final String MISSION_CREATED_ROUTING_KEY = "mission.created";
    public static final String MISSION_CREATED_QUEUE = "mission.created.queue";

    @Bean
    public TopicExchange missionExchange() {
        return new TopicExchange(MISSION_EXCHANGE, true, false);
    }

    @Bean
    public Queue missionCreatedQueue() {
        return QueueBuilder.durable(MISSION_CREATED_QUEUE).build();
    }

    @Bean
    public Binding missionCreatedBinding(Queue missionCreatedQueue, TopicExchange missionExchange) {
        return BindingBuilder.bind(missionCreatedQueue)
                .to(missionExchange)
                .with(MISSION_CREATED_ROUTING_KEY);
    }

    @Bean
    public Jackson2JsonMessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory,
                                         Jackson2JsonMessageConverter messageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter);
        return template;
    }
}
