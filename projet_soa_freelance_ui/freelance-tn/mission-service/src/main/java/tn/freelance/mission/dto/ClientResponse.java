package tn.freelance.mission.dto;

import lombok.Builder;
import lombok.Data;
import java.time.Instant;

@Data
@Builder
public class ClientResponse {
    private String id;
    private String name;
    private String email;
    private String company;
    private Instant createdAt;
}
