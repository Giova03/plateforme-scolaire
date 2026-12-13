package fr.scolaria.depot;

import fr.scolaria.entite.Matiere;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MatiereRepository extends JpaRepository<Matiere, Long> {
    List<Matiere> findAllByOrderByLibelleAsc();
}
