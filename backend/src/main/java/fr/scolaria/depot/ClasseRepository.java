package fr.scolaria.depot;

import fr.scolaria.entite.Classe;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ClasseRepository extends JpaRepository<Classe, Long> {
    List<Classe> findAllByOrderByLibelleAsc();
    List<Classe> findAll();
    Optional<Classe> findByLibelle(String libelle);
}
