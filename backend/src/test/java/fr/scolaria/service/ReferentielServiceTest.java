package fr.scolaria.service;

import fr.scolaria.api.ApiDtos;
import fr.scolaria.depot.MatiereRepository;
import fr.scolaria.depot.PeriodeRepository;
import fr.scolaria.entite.Matiere;
import fr.scolaria.entite.Periode;
import fr.scolaria.erreur.ErreurHttp;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/** Referentiel : matieres et periodes. */
class ReferentielServiceTest {

    private MatiereRepository matieres;
    private PeriodeRepository periodes;
    private ReferentielService service;

    @BeforeEach
    void installer() {
        matieres = Mockito.mock(MatiereRepository.class);
        periodes = Mockito.mock(PeriodeRepository.class);
        service = new ReferentielService(matieres, periodes);
    }

    @Test
    void lesMatieresSontExposees() {
        Matiere m = new Matiere();
        m.id = 1L;
        m.libelle = "Mathématiques";
        m.code = "MATH";
        when(matieres.findAllByOrderByLibelleAsc()).thenReturn(List.of(m));
        List<ApiDtos.MatiereVue> vues = service.matieres();
        assertEquals(1, vues.size());
        assertEquals("MATH", vues.get(0).code());
    }

    @Test
    void lesPeriodesSontExposeesAvecLEtat() {
        Periode t1 = new Periode();
        t1.id = 1L;
        t1.libelle = "1er trimestre";
        t1.anneeScolaire = "2025-2026";
        t1.dateDebut = LocalDate.of(2025, 9, 1);
        t1.dateFin = LocalDate.of(2025, 11, 30);
        t1.ouverte = false;
        Periode t2 = new Periode();
        t2.id = 2L;
        t2.libelle = "2e trimestre";
        t2.ouverte = true;
        when(periodes.findAllByOrderByIdAsc()).thenReturn(List.of(t1, t2));
        List<ApiDtos.PeriodeVue> vues = service.periodes();
        assertFalse(vues.get(0).ouverte());
        assertTrue(vues.get(1).ouverte());
    }

    @Test
    void periodeInconnueDonne404() {
        when(periodes.findById(42L)).thenReturn(Optional.empty());
        assertThrows(ErreurHttp.class, () -> service.periodeOu404(42L));
        assertThrows(ResponseStatusException.class, () -> service.matiereOu404(42L));
    }
}
