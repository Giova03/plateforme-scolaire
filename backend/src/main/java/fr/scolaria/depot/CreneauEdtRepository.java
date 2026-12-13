package fr.scolaria.depot;

import fr.scolaria.entite.CreneauEdt;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CreneauEdtRepository extends JpaRepository<CreneauEdt, Long> {
    List<CreneauEdt> findByClasseIdOrderByJourAscHeureDebutAsc(Long classeId);
    List<CreneauEdt> findByClasseIdInOrderByJourAscHeureDebutAsc(List<Long> classes);
    List<CreneauEdt> findByProfesseurIdOrderByJourAscHeureDebutAsc(Long professeurId);
}
