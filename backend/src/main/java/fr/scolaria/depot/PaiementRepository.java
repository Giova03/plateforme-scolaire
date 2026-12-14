package fr.scolaria.depot;

import fr.scolaria.entite.Paiement;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.math.BigDecimal;
import java.util.List;

public interface PaiementRepository extends JpaRepository<Paiement, Long> {

    @Query("select coalesce(sum(p.montant), 0) from Paiement p")
    BigDecimal sommeEncaissee();

    List<Paiement> findByReferenceContainingIgnoreCase(String fragment, Pageable pageable);
}
