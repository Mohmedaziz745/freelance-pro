package tn.freelance.mission.dto;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Data
@Builder
public class MissionResponse {
    private String id;
    private String title;
    private String description;
    private BigDecimal budget;
    private String status;
    private String matchStatus;
    private String clientId;
    private List<String> requiredSkills;
    private List<FreelancerMatchDto> suggestedFreelancers;
    private Instant createdAt;
    private Instant updatedAt;
}
