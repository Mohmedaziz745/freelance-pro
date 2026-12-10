package tn.freelance.mission.dto;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.Instant;

@Data
@Builder
public class PropositionResponse {
    private String id;
    private String missionId;
    private String freelancerId;
    private String freelancerName;
    private BigDecimal amount;
    private String coverLetter;
    private String status;
    private String paymentId;
    private String paymentStatus;
    private Instant createdAt;
    private Instant updatedAt;
}
