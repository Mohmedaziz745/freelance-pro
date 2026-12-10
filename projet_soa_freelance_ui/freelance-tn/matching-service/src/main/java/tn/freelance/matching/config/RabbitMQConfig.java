package tn.freelance.matching.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    @Bean
    public TopicExchange missionExchange() {
        return new TopicExchange("freelance.missions", true, false);
    }

    @Bean
    public Queue missionCreatedQueue() {
        return QueueBuilder.durable("mission.created.queue").build();
    }

    @Bean
    public Binding missionCreatedBinding(Queue missionCreatedQueue, TopicExchange missionExchange) {
        return BindingBuilder.bind(missionCreatedQueue)
                .to(missionExchange).with("mission.created");
    }

    @Bean
    public Jackson2JsonMessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
