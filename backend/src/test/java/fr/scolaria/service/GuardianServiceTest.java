package fr.scolaria.service;

import fr.scolaria.api.ApiDtosV3;
import fr.scolaria.depot.AbsenceRepository;
import fr.scolaria.depot.AlerteRepository;
import fr.scolaria.depot.ClasseRepository;
import fr.scolaria.depot.EleveRepository;
import fr.scolaria.depot.NoteRepository;
import fr.scolaria.depot.PeriodeRepository;
import fr.scolaria.depot.ScoreGuardianRepository;
import fr.scolaria.entite.Absence;
import fr.scolaria.entite.Alerte;
import fr.scolaria.entite.Classe;
import fr.scolaria.entite.Eleve;
import fr.scolaria.entite.Note;
import fr.scolaria.entite.Periode;
import fr.scolaria.entite.Utilisateur;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

/** Guardian AI : scores explicables (risque, engagement, progression) et alertes dedupliquees. */
@ExtendWith(MockitoExtension.class)
class GuardianServiceTest {

    @Mock private NoteRepository notes;
    @Mock private AbsenceRepository absences;
    @Mock private AlerteRepository alertes;
    @Mock private ScoreGuardianRepository scores;
    @Mock private EleveRepository eleves;
    @Mock private PeriodeRepository periodes;
    @Mock private ClasseRepository classes;
    @Mock private PerimetreAccesService perimetre;

    private GuardianService service;
    private Utilisateur admin;
    private Periode t1;
    private Periode t2;
    private Eleve e1;
    private Classe classe;

    @BeforeEach
    void installer() {
        service = new GuardianService(notes, absences, alertes, scores, eleves, periodes, classes, perimetre);
        admin = new Utilisateur();
        admin.id = 1L; admin.role = Utilisateur.ADMIN;
        t1 = new Periode(); t1.id = 1L; t1.anneeScolaire = "2025-2026";
        t1.dateDebut = LocalDate.of(2025, 9, 1); t1.dateFin = LocalDate.of(2025, 11, 30);
        t2 = new Periode(); t2.id = 2L; t2.anneeScolaire = "2025-2026";
        t2.dateDebut = LocalDate.of(2025, 12, 1); t2.dateFin = LocalDate.of(2026, 3, 31);
        e1 = new Eleve(); e1.id = 101L; e1.nom = "Bernard"; e1.prenom = "Alicia"; e1.classeId = 1L;
        classe = new Classe(); classe.id = 1L; classe.libelle = "6e A"; classe.niveau = "6e";
        lenient().when(periodes.findById(2L)).thenReturn(Optional.of(t2));
        lenient().when(periodes.findAllByOrderByAnneeScolaireAscDateDebutAsc()).thenReturn(List.of(t1, t2));
        lenient().when(classes.findById(1L)).thenReturn(Optional.of(classe));
    }

    private Note note(Long eleveId, Long periodeId, String valeur) {
        Note n = new Note();
        n.eleveId = eleveId; n.enseignementId = 11L; n.periodeId = periodeId;
        n.valeur = new BigDecimal(valeur); n.coefficient = new BigDecimal("1.00");
        return n;
    }

    private Absence absence(boolean justifiee) {
        Absence a = new Absence();
        a.eleveId = 101L; a.dateAbs = LocalDate.of(2026, 1, 10); a.justifiee = justifiee;
        return a;
    }

    private void stubberEleveVisible() {
        when(perimetre.elevesAccessibles(admin)).thenReturn(List.of(e1));
        when(alertes.findByEleveIdInAndPeriodeId(anyCollection(), any())).thenReturn(List.of());
        when(scores.findByEleveIdAndPeriodeId(101L, 2L)).thenReturn(Optional.empty());
        lenient().when(scores.save(any())).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(alertes.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void baisseDesResultatsEtAbsencesProduisentLeScoreAttendu() {
        stubberEleveVisible();
        when(notes.findByPeriodeId(2L)).thenReturn(List.of(note(101L, 2L, "9.00")));
        when(notes.findByPeriodeId(1L)).thenReturn(List.of(note(101L, 1L, "14.00")));
        when(absences.findByEleveIdInAndDateAbsBetween(anyCollection(), any(), any()))
                .thenReturn(List.of(absence(false), absence(false), absence(false), absence(false),
                        absence(true), absence(true)));

        List<ApiDtosV3.EleveGuardianVue> vues = service.analyser(admin, 2L);

        assertEquals(1, vues.size());
        ApiDtosV3.EleveGuardianVue v = vues.get(0);
        // risque = min(45, 5*3) + min(40, 1*4) + min(30, 4*3+2) = 15 + 4 + 14 = 33
        assertEquals(33, v.risque());
        // engagement = 100 - 4*6 - 2*2 = 72 (pas de progression positive)
        assertEquals(72, v.engagement());
        // progression = 50 + (9 - 14) * 10 = 0
        assertEquals(0, v.progression());
        assertEquals("9.00", v.moyenne().toPlainString());
        assertEquals("14.00", v.moyennePrecedente().toPlainString());
        assertEquals(1, v.alertes().size());
        assertEquals(Alerte.BAISSE_RESULTATS, v.alertes().get(0).type());
        assertEquals("CRITIQUE", v.alertes().get(0).gravite());
    }

    @Test
    void moyenneSousLeSeuilDEchecDeclencheUneAlerteCritique() {
        stubberEleveVisible();
        when(notes.findByPeriodeId(2L)).thenReturn(List.of(note(101L, 2L, "7.00")));
        when(notes.findByPeriodeId(1L)).thenReturn(List.of(note(101L, 1L, "8.00")));
        when(absences.findByEleveIdInAndDateAbsBetween(anyCollection(), any(), any())).thenReturn(List.of());

        List<ApiDtosV3.EleveGuardianVue> vues = service.analyser(admin, 2L);

        ApiDtosV3.EleveGuardianVue v = vues.get(0);
        assertEquals(7.00, v.moyenne().doubleValue(), 0.001);
        assertTrue(v.alertes().stream().anyMatch(a -> Alerte.ECHEC.equals(a.type())));
        assertEquals(40, v.progression());
    }

    @Test
    void decrochageDetecteSurRisqueEleveAvecAbsencesEtBaisse() {
        stubberEleveVisible();
        when(notes.findByPeriodeId(2L)).thenReturn(List.of(note(101L, 2L, "5.00")));
        when(notes.findByPeriodeId(1L)).thenReturn(List.of(note(101L, 1L, "14.00")));
        when(absences.findByEleveIdInAndDateAbsBetween(anyCollection(), any(), any()))
                .thenReturn(List.of(absence(false), absence(false), absence(false), absence(false),
                        absence(false), absence(false), absence(false), absence(false), absence(false), absence(false),
                        absence(true), absence(true)));

        List<ApiDtosV3.EleveGuardianVue> vues = service.analyser(admin, 2L);

        ApiDtosV3.EleveGuardianVue v = vues.get(0);
        // risque = min(45, 9*3=27) + min(40, 5*4=20) + min(30, 10*3+2=32 -> 30) = 77
        assertEquals(77, v.risque());
        assertEquals(4, v.alertes().size());
        assertTrue(v.alertes().stream().anyMatch(a -> Alerte.DECROCHAGE.equals(a.type())));
        assertTrue(v.alertes().stream().anyMatch(a -> Alerte.ABSENCES.equals(a.type())));
        assertTrue(v.alertes().stream().anyMatch(a -> Alerte.ECHEC.equals(a.type())));
        assertTrue(v.alertes().stream().anyMatch(a -> Alerte.BAISSE_RESULTATS.equals(a.type())));
    }

    @Test
    void sansReferencePrecedenteLaProgressionEstNeutre() {
        stubberEleveVisible();
        when(notes.findByPeriodeId(2L)).thenReturn(List.of(note(101L, 2L, "12.00")));
        when(notes.findByPeriodeId(1L)).thenReturn(List.of());
        when(absences.findByEleveIdInAndDateAbsBetween(anyCollection(), any(), any())).thenReturn(List.of());

        List<ApiDtosV3.EleveGuardianVue> vues = service.analyser(admin, 2L);

        ApiDtosV3.EleveGuardianVue v = vues.get(0);
        assertEquals(50, v.progression());
        assertTrue(v.alertes().isEmpty());
        assertEquals(0, v.risque());
        assertEquals(100, v.engagement());
    }

    @Test
    void perimetreVideRetourneListeVide() {
        when(perimetre.elevesAccessibles(admin)).thenReturn(List.of());

        assertTrue(service.analyser(admin, 2L).isEmpty());
    }

    @Test
    void scoresUnitairesAuxBornes() {
        assertEquals(0, GuardianService.scoreRisque(new BigDecimal("15.00"), new BigDecimal("14.00"), 0, 0));
        assertEquals(100, GuardianService.scoreRisque(new BigDecimal("0.00"), new BigDecimal("20.00"), 20, 20));
        assertEquals(0, GuardianService.scoreEngagement(30, 0, null, null));
        assertEquals(50, GuardianService.scoreProgression(null, null));
        assertEquals(100, GuardianService.scoreProgression(new BigDecimal("20.00"), new BigDecimal("10.00")));
    }
}
