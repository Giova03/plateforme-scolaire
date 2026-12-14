package fr.scolaria.depot;

import fr.scolaria.entite.Deliberation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface DeliberationRepository extends JpaRepository<Deliberation, Long> {

    Optional<Deliberation> findByClasseIdAndPeriodeId(Long classeId, Long periodeId);

    boolean existsByClasseIdAndPeriodeIdAndStatut(Long classeId, Long periodeId, String statut);
}
