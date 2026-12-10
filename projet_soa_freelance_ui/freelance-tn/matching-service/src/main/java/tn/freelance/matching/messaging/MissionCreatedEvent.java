package tn.freelance.matching.messaging;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MissionCreatedEvent {
    private String missionId;
    private String title;
    private String clientId;
    private BigDecimal budget;
    private List<String> requiredSkills;
    private Instant createdAt;
}
