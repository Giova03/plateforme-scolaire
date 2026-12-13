package fr.scolaria.depot;

import fr.scolaria.entite.Professeur;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ProfesseurRepository extends JpaRepository<Professeur, Long> {
    Optional<Professeur> findByUtilisateurId(Long utilisateurId);
}
