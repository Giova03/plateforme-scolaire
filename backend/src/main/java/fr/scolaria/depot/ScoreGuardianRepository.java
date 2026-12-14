package fr.scolaria.depot;

import fr.scolaria.entite.ScoreGuardian;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ScoreGuardianRepository extends JpaRepository<ScoreGuardian, Long> {

    Optional<ScoreGuardian> findByEleveIdAndPeriodeId(Long eleveId, Long periodeId);

    List<ScoreGuardian> findByEleveIdIn(Collection<Long> eleveIds);
}
