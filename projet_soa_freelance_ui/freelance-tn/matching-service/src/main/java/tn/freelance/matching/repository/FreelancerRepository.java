package tn.freelance.matching.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.freelance.matching.model.Freelancer;

import java.util.Optional;

@Repository
public interface FreelancerRepository extends JpaRepository<Freelancer, String> {
    Optional<Freelancer> findByEmail(String email);
    boolean existsByEmail(String email);
}
