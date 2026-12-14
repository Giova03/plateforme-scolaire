package fr.scolaria.depot;

import fr.scolaria.entite.ResultatDeliberation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ResultatDeliberationRepository extends JpaRepository<ResultatDeliberation, Long> {

    List<ResultatDeliberation> findByDeliberationIdOrderByRangAsc(Long deliberationId);

    void deleteByDeliberationId(Long deliberationId);
}
