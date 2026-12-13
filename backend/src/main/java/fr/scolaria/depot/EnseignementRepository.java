package fr.scolaria.depot;

import fr.scolaria.entite.Enseignement;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EnseignementRepository extends JpaRepository<Enseignement, Long> {
    List<Enseignement> findByProfesseurId(Long professeurId);
    List<Enseignement> findByClasseId(Long classeId);
    List<Enseignement> findByClasseIdIn(List<Long> classes);
    boolean existsByProfesseurIdAndClasseId(Long professeurId, Long classeId);
}
