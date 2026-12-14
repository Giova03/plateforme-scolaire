package fr.scolaria.depot;

import fr.scolaria.entite.Periode;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PeriodeRepository extends JpaRepository<Periode, Long> {
    List<Periode> findAllByOrderByIdAsc();

    List<Periode> findAllByOrderByAnneeScolaireAscDateDebutAsc();
}
