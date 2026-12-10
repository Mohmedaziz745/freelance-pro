package tn.freelance.mission.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class PropositionRequest {
    @NotBlank(message = "Freelancer ID is required")
    private String freelancerId;

    private String freelancerName;

    @Positive(message = "Amount must be positive")
    private BigDecimal amount;

    private String coverLetter;
}
