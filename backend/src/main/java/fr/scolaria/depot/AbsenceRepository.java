package fr.scolaria.depot;

import fr.scolaria.entite.Absence;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface AbsenceRepository extends JpaRepository<Absence, Long> {

    List<Absence> findByDateAbsBetween(LocalDate debut, LocalDate fin);

    List<Absence> findByEleveIdIn(Collection<Long> eleveIds);

    List<Absence> findByEleveIdInAndDateAbsBetween(Collection<Long> eleveIds, LocalDate debut, LocalDate fin);

    List<Absence> findByEleveIdOrderByDateAbsDesc(Long eleveId);
}
