package tn.freelance.mission.dto;

import lombok.Builder;
import lombok.Data;
import java.util.List;

@Data
@Builder
public class FreelancerResponse {
    private String freelancerId;
    private String name;
    private String email;
    private List<String> skills;
    private double averageRating;
    private String message;
}
