package tn.freelance.mission.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import tn.freelance.mission.config.RabbitMQConfig;

@Component
@RequiredArgsConstructor
@Slf4j
public class MissionEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public void publishMissionCreated(MissionCreatedEvent event) {
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.MISSION_EXCHANGE,
                    RabbitMQConfig.MISSION_CREATED_ROUTING_KEY,
                    event);
            log.info("[RabbitMQ] Published MissionCreated event for missionId={}", event.getMissionId());
        } catch (Exception e) {
            // Non-blocking: messaging failure should not break the main flow
            log.warn("[RabbitMQ] Failed to publish MissionCreated event: {}", e.getMessage());
        }
    }
}
