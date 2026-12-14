package fr.scolaria.depot;

import fr.scolaria.entite.Note;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface NoteRepository extends JpaRepository<Note, Long> {

    List<Note> findByEleveIdAndPeriodeId(Long eleveId, Long periodeId);

    List<Note> findByEleveId(Long eleveId);

    List<Note> findByEnseignementId(Long enseignementId);

    List<Note> findByEnseignementIdIn(List<Long> enseignementIds);

    @Query("select n from Note n where (:eleveId is null or n.eleveId = :eleveId) " +
            "and (:enseignementId is null or n.enseignementId = :enseignementId) " +
            "and (:periodeId is null or n.periodeId = :periodeId) order by n.dateNote desc, n.id desc")
    List<Note> rechercher(@Param("eleveId") Long eleveId,
                          @Param("enseignementId") Long enseignementId,
                          @Param("periodeId") Long periodeId);

    long countByPeriodeId(Long periodeId);

    List<Note> findByPeriodeId(Long periodeId);

    @Query("select n from Note n where lower(n.intitule) like lower(concat('%', :q, '%'))")
    List<Note> rechercherParIntitule(@Param("q") String q, Pageable pageable);
}
