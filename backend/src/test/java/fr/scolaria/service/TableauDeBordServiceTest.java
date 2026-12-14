package fr.scolaria.service;

import fr.scolaria.api.ApiDtosV3;
import fr.scolaria.depot.AbsenceRepository;
import fr.scolaria.depot.AlerteRepository;
import fr.scolaria.depot.ClasseRepository;
import fr.scolaria.depot.EleveRepository;
import fr.scolaria.depot.FraisRepository;
import fr.scolaria.depot.NoteRepository;
import fr.scolaria.depot.PaiementRepository;
import fr.scolaria.depot.PeriodeRepository;
import fr.scolaria.depot.ProfesseurRepository;
import fr.scolaria.depot.UtilisateurRepository;
import fr.scolaria.entite.Absence;
import fr.scolaria.entite.Classe;
import fr.scolaria.entite.Note;
import fr.scolaria.entite.Periode;
import fr.scolaria.entite.Utilisateur;
import fr.scolaria.erreur.ErreurHttp;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;
import org.springframework.http.HttpStatus;

/** KPI executifs : effectifs, reussite, assiduite, finance, alertes, tendances. */
@ExtendWith(MockitoExtension.class)
class TableauDeBordServiceTest {

    @Mock private EleveRepository eleves;
    @Mock private ClasseRepository classes;
    @Mock private ProfesseurRepository professeurs;
    @Mock private UtilisateurRepository utilisateurs;
    @Mock private NoteRepository notes;
    @Mock private PeriodeRepository periodes;
    @Mock private AbsenceRepository absences;
    @Mock private FraisRepository frais;
    @Mock private PaiementRepository paiements;
    @Mock private AlerteRepository alertes;
    @Mock private PerimetreAccesService perimetre;

    private TableauDeBordService service;
    private Utilisateur admin;
    private Periode t1;
    private Periode t2;

    @BeforeEach
    void installer() {
        service = new TableauDeBordService(eleves, classes, professeurs, utilisateurs, notes, periodes,
                absences, frais, paiements, alertes, perimetre);
        admin = new Utilisateur();
        admin.id = 1L; admin.role = Utilisateur.ADMIN;
        t1 = new Periode(); t1.id = 1L; t1.libelle = "1er trimestre"; t1.anneeScolaire = "2025-2026";
        t1.dateDebut = LocalDate.of(2025, 9, 1); t1.dateFin = LocalDate.of(2025, 11, 30);
        t2 = new Periode(); t2.id = 2L; t2.libelle = "2e trimestre"; t2.anneeScolaire = "2025-2026";
        t2.dateDebut = LocalDate.of(2025, 12, 1); t2.dateFin = LocalDate.of(2026, 3, 31);
    }

    private Note note(Long eleveId, String valeur) {
        Note n = new Note();
        n.eleveId = eleveId; n.enseignementId = 11L; n.periodeId = 1L;
        n.valeur = new BigDecimal(valeur); n.coefficient = new BigDecimal("1.00");
        return n;
    }

    @Test
    void kpiCompletsPourLaDirection() {
        when(perimetre.estAdmin(admin)).thenReturn(true);
        when(eleves.count()).thenReturn(10L);
        Classe c1 = new Classe(); c1.id = 1L; c1.niveau = "6e";
        Classe c2 = new Classe(); c2.id = 2L; c2.niveau = "5e";
        when(classes.findAll()).thenReturn(List.of(c1, c2));
        when(eleves.countByClasseId(1L)).thenReturn(6L);
        when(eleves.countByClasseId(2L)).thenReturn(4L);
        when(professeurs.count()).thenReturn(3L);
        when(utilisateurs.countByRoleAndDernierAccesAfter(org.mockito.ArgumentMatchers.eq(Utilisateur.PARENT), any()))
                .thenReturn(2L);
        when(periodes.findAllByOrderByAnneeScolaireAscDateDebutAsc()).thenReturn(List.of(t1, t2));
        when(notes.countByPeriodeId(2L)).thenReturn(0L);
        when(notes.countByPeriodeId(1L)).thenReturn(10L);
        // 6 eleves admis (12.00), 4 eleves sous 10 (8.00)
        when(notes.findByPeriodeId(1L)).thenReturn(List.of(
                note(1L, "12.00"), note(2L, "12.00"), note(3L, "12.00"), note(4L, "12.00"),
                note(5L, "12.00"), note(6L, "12.00"),
                note(7L, "8.00"), note(8L, "8.00"), note(9L, "8.00"), note(10L, "8.00")));
        when(absences.findByDateAbsBetween(t1.dateDebut, t1.dateFin)).thenReturn(List.of(
                absence(false), absence(false), absence(false), absence(false),
                absence(true), absence(true), absence(true), absence(true), absence(true),
                absence(true), absence(true)));
        // 11 absences : 4 non justifiees + 7 justifiees -> taux 4/11 = 36.4 %
        when(frais.sommeDue("ANNULE")).thenReturn(new BigDecimal("1000.00"));
        when(paiements.sommeEncaissee()).thenReturn(new BigDecimal("500.00"));
        when(alertes.countByStatutAndGravite("OUVERTE", "CRITIQUE")).thenReturn(3L);

        ApiDtosV3.TableauDeBordVue vue = service.vue(admin);

        assertEquals(10L, vue.effectifGlobal());
        assertEquals(2, vue.effectifParNiveau().size());
        assertEquals(3L, vue.enseignants());
        assertEquals(2L, vue.parentsActifs());
        assertEquals(0, vue.tauxReussite().compareTo(new BigDecimal("60.0")));
        assertEquals(0, vue.tauxAbsenteisme().compareTo(new BigDecimal("36.4")));
        assertEquals(4L, vue.absencesNonJustifiees());
        assertEquals(11L, vue.absencesTotal());
        assertEquals(0, vue.tauxPaiement().compareTo(new BigDecimal("50.0")));
        assertEquals(3L, vue.alertesCritiques());
        assertEquals(1, vue.tendances().size());
        assertEquals("1er trimestre", vue.tendances().get(0).libelle());
        assertEquals(0, vue.tendances().get(0).moyenne().compareTo(new BigDecimal("10.40")));
    }

    private Absence absence(boolean justifiee) {
        Absence a = new Absence();
        a.dateAbs = LocalDate.of(2025, 10, 5);
        a.justifiee = justifiee;
        return a;
    }

    @Test
    void accesReserveAuxAdministrateurs() {
        Utilisateur prof = new Utilisateur();
        prof.id = 2L; prof.role = Utilisateur.PROFESSEUR;
        when(perimetre.estAdmin(prof)).thenReturn(false);

        ErreurHttp e = assertThrows(ErreurHttp.class, () -> service.vue(prof));
        assertEquals(HttpStatus.FORBIDDEN, e.getStatusCode());
    }
}
