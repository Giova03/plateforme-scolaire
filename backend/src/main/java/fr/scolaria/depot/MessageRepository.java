package fr.scolaria.depot;

import fr.scolaria.entite.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.UUID;

public interface MessageRepository extends JpaRepository<Message, Long> {

    Page<Message> findByDestinataireId(Long destinataireId, Pageable pageable);

    Page<Message> findByExpediteurId(Long expediteurId, Pageable pageable);

    long countByDestinataireIdAndLuFalse(Long destinataireId);

    List<Message> findByFilUuidOrderByCreeLeAsc(UUID filUuid);

    @Query("select count(m) from Message m where m.filUuid = :fil " +
            "and (m.expediteurId = :uid or m.destinataireId = :uid)")
    long countParticipant(@Param("fil") UUID fil, @Param("uid") Long uid);
}
