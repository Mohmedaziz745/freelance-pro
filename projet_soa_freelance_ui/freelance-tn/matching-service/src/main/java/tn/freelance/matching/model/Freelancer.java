package tn.freelance.matching.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
import java.util.List;

@Entity
@Table(name = "freelancers")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Freelancer {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    /** Comma-separated skills list */
    @Column(name = "skills", columnDefinition = "TEXT")
    private String skills;

    @Column(name = "average_rating")
    @Builder.Default
    private double averageRating = 0.0;

    @Column(name = "rating_count")
    @Builder.Default
    private int ratingCount = 0;

    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @PrePersist
    public void prePersist() {
        this.createdAt = Instant.now();
    }

    /** Returns skills as a List for convenience */
    public List<String> getSkillList() {
        if (skills == null || skills.isBlank()) return List.of();
        return List.of(skills.split(","));
    }
}
