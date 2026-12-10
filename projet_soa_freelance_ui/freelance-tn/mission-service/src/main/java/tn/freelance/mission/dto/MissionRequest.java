package tn.freelance.mission.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data
public class MissionRequest {
    @NotBlank(message = "Title is required")
    private String title;

    private String description;

    @Positive(message = "Budget must be positive")
    private BigDecimal budget;

    @NotBlank(message = "Client ID is required")
    private String clientId;

    /** Skills required for this mission */
    private List<String> requiredSkills;
}
