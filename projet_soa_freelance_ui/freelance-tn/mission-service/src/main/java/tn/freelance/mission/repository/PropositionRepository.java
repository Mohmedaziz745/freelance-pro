package tn.freelance.mission.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.freelance.mission.model.Proposition;

import java.util.List;

@Repository
public interface PropositionRepository extends JpaRepository<Proposition, String> {
    List<Proposition> findByMissionId(String missionId);
    boolean existsByMissionIdAndFreelancerId(String missionId, String freelancerId);
    List<Proposition> findByPaymentStatusAndStatus(
            Proposition.PaymentStatus paymentStatus,
            Proposition.PropositionStatus status);
}
