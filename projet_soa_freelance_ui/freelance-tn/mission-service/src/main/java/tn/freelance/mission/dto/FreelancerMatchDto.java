package tn.freelance.mission.dto;

import lombok.Builder;
import lombok.Data;
import java.util.List;

@Data
@Builder
public class FreelancerMatchDto {
    private String freelancerId;
    private String name;
    private String email;
    private List<String> skills;
    private double score;
    private double averageRating;
}
