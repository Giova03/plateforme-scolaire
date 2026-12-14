package fr.scolaria.depot;

import fr.scolaria.entite.Classe;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ClasseRepository extends JpaRepository<Classe, Long> {
    List<Classe> findAllByOrderByLibelleAsc();
    List<Classe> findAll();
    Optional<Classe> findByLibelle(String libelle);

    @Query("select c from Classe c where lower(c.libelle) like lower(concat('%', :q, '%')) " +
            "or lower(c.niveau) like lower(concat('%', :q, '%'))")
    List<Classe> rechercher(@Param("q") String q, Pageable pageable);
}
