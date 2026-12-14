package fr.scolaria.depot;

import fr.scolaria.entite.Alerte;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AlerteRepository extends JpaRepository<Alerte, Long> {

    List<Alerte> findByEleveIdIn(Collection<Long> eleveIds);

    List<Alerte> findByEleveIdOrderByCreeLeDesc(Long eleveId);

    Optional<Alerte> findByEleveIdAndPeriodeIdAndType(Long eleveId, Long periodeId, String type);

    long countByStatutAndGravite(String statut, String gravite);

    List<Alerte> findByEleveIdInAndPeriodeId(Collection<Long> eleveIds, Long periodeId);
}
