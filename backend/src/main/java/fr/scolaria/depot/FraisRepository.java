package fr.scolaria.depot;

import fr.scolaria.entite.FraisScolarite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;

public interface FraisRepository extends JpaRepository<FraisScolarite, Long> {

    List<FraisScolarite> findByEleveId(Long eleveId);

    @Query("select coalesce(sum(f.montant), 0) from FraisScolarite f where f.statut <> :exclu")
    BigDecimal sommeDue(@Param("exclu") String statutExclu);
}
