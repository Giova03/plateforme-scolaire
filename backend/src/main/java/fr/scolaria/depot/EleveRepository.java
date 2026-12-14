package fr.scolaria.depot;

import fr.scolaria.entite.Eleve;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface EleveRepository extends JpaRepository<Eleve, Long> {

    Page<Eleve> findByClasseId(Long classeId, Pageable pageable);

    List<Eleve> findByClasseIdOrderByNomAscPrenomAsc(Long classeId);

    Optional<Eleve> findByUtilisateurId(Long utilisateurId);

    long countByClasseId(Long classeId);

    @Query("select e from Eleve e where (:classeId is null or e.classeId = :classeId) " +
            "and (lower(concat(e.prenom, ' ', e.nom)) like lower(concat('%', :q, '%')) " +
            "or lower(concat(e.nom, ' ', e.prenom)) like lower(concat('%', :q, '%')))")
    Page<Eleve> rechercher(@Param("classeId") Long classeId, @Param("q") String q, Pageable pageable);

    @Query(value = "select e.* from eleves e join parent_eleve pe on pe.eleve_id = e.id " +
            "where pe.parent_id = :parentId order by e.nom, e.prenom", nativeQuery = true)
    List<Eleve> enfantsDeParent(@Param("parentId") Long parentId);

    @Query("select e from Eleve e where e.classeId in :classes")
    List<Eleve> findByClasseIdIn(@Param("classes") List<Long> classes);

    @Query("select e from Eleve e where e.classeId in :classes " +
            "and (lower(concat(e.prenom, ' ', e.nom)) like lower(concat('%', :q, '%')) " +
            "or lower(concat(e.nom, ' ', e.prenom)) like lower(concat('%', :q, '%')))")
    List<Eleve> rechercherDansClasses(@Param("classes") List<Long> classes, @Param("q") String q, Pageable pageable);

    @Query("select e from Eleve e where lower(concat(e.prenom, ' ', e.nom)) like lower(concat('%', :q, '%')) " +
            "or lower(concat(e.nom, ' ', e.prenom)) like lower(concat('%', :q, '%'))")
    List<Eleve> rechercherTous(@Param("q") String q, Pageable pageable);
}
