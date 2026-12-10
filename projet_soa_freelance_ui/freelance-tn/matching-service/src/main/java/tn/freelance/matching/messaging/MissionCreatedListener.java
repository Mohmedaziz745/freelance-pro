package tn.freelance.matching.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Consumes MissionCreated events from RabbitMQ.
 * Logs the event – could be used to pre-cache match results.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class MissionCreatedListener {

    @RabbitListener(queues = "mission.created.queue")
    public void onMissionCreated(MissionCreatedEvent event) {
        log.info("[RabbitMQ] Received MissionCreated event: missionId={}, skills={}",
                event.getMissionId(), event.getRequiredSkills());
        // Future: pre-warm cache with matching results
    }
}
