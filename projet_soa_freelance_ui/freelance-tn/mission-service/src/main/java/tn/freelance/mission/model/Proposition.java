package tn.freelance.mission.model;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "propositions")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Proposition {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mission_id", nullable = false)
    private Mission mission;

    /** ID of the freelancer (lives in matching-service) */
    @Column(name = "freelancer_id", nullable = false)
    private String freelancerId;

    @Column(name = "freelancer_name")
    private String freelancerName;

    private BigDecimal amount;

    @Column(columnDefinition = "TEXT")
    private String coverLetter;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PropositionStatus status;

    /** Payment ID returned by payment-service after acceptance */
    @Column(name = "payment_id")
    private String paymentId;

    @Column(name = "payment_status")
    @Enumerated(EnumType.STRING)
    private PaymentStatus paymentStatus;

    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @PrePersist
    public void prePersist() {
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
        if (this.status == null) this.status = PropositionStatus.PENDING;
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = Instant.now();
    }

    public enum PropositionStatus {
        PENDING, ACCEPTED, REJECTED
    }

    public enum PaymentStatus {
        NONE, PAYMENT_PENDING, COMPLETED, FAILED, REFUNDED
    }
}
