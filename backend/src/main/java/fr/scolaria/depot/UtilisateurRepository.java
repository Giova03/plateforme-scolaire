package fr.scolaria.depot;

import fr.scolaria.entite.Utilisateur;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.Optional;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {

    @Query("select u from Utilisateur u where lower(u.email) = lower(:email)")
    Optional<Utilisateur> findByEmailIgnoreCase(@Param("email") String email);

    @Query("select u from Utilisateur u where (:role is null or u.role = :role) " +
            "and (lower(u.nom) like lower(concat('%', :q, '%')) " +
            "or lower(u.prenom) like lower(concat('%', :q, '%')) " +
            "or lower(u.email) like lower(concat('%', :q, '%'))) " +
            "order by u.nom, u.prenom")
    Page<Utilisateur> rechercher(@Param("q") String q, @Param("role") String role, Pageable pageable);

    @Query("select count(u) from Utilisateur u where lower(u.email) = lower(:email)")
    long countByEmailIgnoreCase(@Param("email") String email);

    long countByRoleAndDernierAccesAfter(String role, Instant limite);
}
