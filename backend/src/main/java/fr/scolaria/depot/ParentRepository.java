package fr.scolaria.depot;

import fr.scolaria.entite.Parent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ParentRepository extends JpaRepository<Parent, Long> {
    Optional<Parent> findByUtilisateurId(Long utilisateurId);
}
