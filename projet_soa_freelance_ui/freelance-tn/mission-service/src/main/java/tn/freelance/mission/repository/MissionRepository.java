package tn.freelance.mission.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.freelance.mission.model.Mission;
import tn.freelance.mission.model.Proposition;

import java.util.List;

@Repository
public interface MissionRepository extends JpaRepository<Mission, String> {
    List<Mission> findByClientId(String clientId);
    List<Mission> findByStatus(Mission.MissionStatus status);
}
