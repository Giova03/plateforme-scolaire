package fr.scolaria.service;

import fr.scolaria.api.ApiDtosV3;
import fr.scolaria.depot.ClasseRepository;
import fr.scolaria.depot.DeliberationRepository;
import fr.scolaria.depot.EleveRepository;
import fr.scolaria.depot.EnseignementRepository;
import fr.scolaria.depot.MatiereRepository;
import fr.scolaria.depot.NoteRepository;
import fr.scolaria.depot.PeriodeRepository;
import fr.scolaria.depot.ResultatDeliberationRepository;
import fr.scolaria.entite.Classe;
import fr.scolaria.entite.Deliberation;
import fr.scolaria.entite.Eleve;
import fr.scolaria.entite.Enseignement;
import fr.scolaria.entite.Matiere;
import fr.scolaria.entite.Note;
import fr.scolaria.entite.Periode;
import fr.scolaria.entite.Utilisateur;
import fr.scolaria.erreur.ErreurHttp;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

/** Moteur de deliberation : moyennes, rangs ex-aequo, credits, decisions aux seuils, conseils. */
@ExtendWith(MockitoExtension.class)
class DeliberationServiceTest {

    @Mock private EleveRepository eleves;
    @Mock private NoteRepository notes;
    @Mock private ClasseRepository classes;
    @Mock private PeriodeRepository periodes;
    @Mock private EnseignementRepository enseignements;
    @Mock private MatiereRepository matieres;
    @Mock private PerimetreAccesService perimetre;
    @Mock private DeliberationRepository deliberations;
    @Mock private ResultatDeliberationRepository resultats;
    @Mock private AuditLogService audit;

    private DeliberationService service;
    private Utilisateur admin;
    private Utilisateur prof;
    private Classe classe;
    private Periode t1;
    private Periode t2;
    private Eleve e1;
    private Eleve e2;
    private Eleve e4;
    private Eleve e5;
    private Enseignement ens1;
    private Enseignement ens2;

    @BeforeEach
    void installer() {
        service = new DeliberationService(eleves, notes, classes, periodes, enseignements, matieres,
                perimetre, deliberations, resultats, audit);
        admin = new Utilisateur();
        admin.id = 1L; admin.role = Utilisateur.ADMIN; admin.nom = "Fontaine"; admin.prenom = "Claire";
        prof = new Utilisateur();
        prof.id = 2L; prof.role = Utilisateur.PROFESSEUR; prof.nom = "Marchand"; prof.prenom = "Sophie";
        classe = new Classe(); classe.id = 1L; classe.libelle = "6e A"; classe.niveau = "6e";
        t1 = new Periode(); t1.id = 1L; t1.libelle = "1er trimestre"; t1.anneeScolaire = "2025-2026";
        t2 = new Periode(); t2.id = 2L; t2.libelle = "2e trimestre"; t2.anneeScolaire = "2025-2026";
        e1 = new Eleve(); e1.id = 101L; e1.nom = "Bernard"; e1.prenom = "Alicia"; e1.classeId = 1L;
        e2 = new Eleve(); e2.id = 102L; e2.nom = "Colin"; e2.prenom = "Bruno"; e2.classeId = 1L;
        e4 = new Eleve(); e4.id = 104L; e4.nom = "Dubois"; e4.prenom = "Chloe"; e4.classeId = 1L;
        e5 = new Eleve(); e5.id = 105L; e5.nom = "Emile"; e5.prenom = "David"; e5.classeId = 1L;
        ens1 = new Enseignement(); ens1.id = 11L; ens1.matiereId = 1L;
        ens2 = new Enseignement(); ens2.id = 12L; ens2.matiereId = 2L;
        lenient().when(classes.findById(1L)).thenReturn(Optional.of(classe));
        lenient().when(periodes.findById(2L)).thenReturn(Optional.of(t2));
        lenient().when(periodes.findAllByOrderByAnneeScolaireAscDateDebutAsc()).thenReturn(List.of(t1, t2));
    }

    private void stubberPerimetreAdmin() {
        when(perimetre.estAdmin(admin)).thenReturn(true);
    }

    private void stubberMatieres() {
        when(enseignements.findAllById(anyList()))
                .thenReturn(List.of(ens1, ens2));
        Matiere m1 = new Matiere(); m1.id = 1L; m1.libelle = "Mathematiques";
        Matiere m2 = new Matiere(); m2.id = 2L; m2.libelle = "Francais";
        when(matieres.findById(1L)).thenReturn(Optional.of(m1));
        when(matieres.findById(2L)).thenReturn(Optional.of(m2));
    }

    private Note note(Long eleveId, Long enseignementId, Long periodeId, String valeur, String coef) {
        Note n = new Note();
        n.eleveId = eleveId; n.enseignementId = enseignementId; n.periodeId = periodeId;
        n.valeur = new BigDecimal(valeur); n.coefficient = new BigDecimal(coef);
        n.dateNote = LocalDate.of(2025, 10, 1);
        return n;
    }

    /** e1 : 12.00 (ADIS) ; e2 : 9.75 (REDOUBLANT) ; e4 : 7.00 (AJOURNE) ; e5 : 5.00 (EXCLU). */
    private void stubberScenarioPrincipal() {
        when(eleves.findByClasseIdOrderByNomAscPrenomAsc(1L)).thenReturn(List.of(e1, e2, e4, e5));
        when(notes.findByPeriodeId(2L)).thenReturn(List.of(
                note(101L, 11L, 2L, "12.00", "1.00"), note(101L, 11L, 2L, "12.00", "1.00"),
                note(102L, 11L, 2L, "10.00", "1.00"), note(102L, 11L, 2L, "9.00", "1.00"),
                note(102L, 12L, 2L, "10.00", "2.00"),
                note(104L, 11L, 2L, "7.00", "1.00"),
                note(105L, 11L, 2L, "5.00", "1.00")));
        when(notes.findByPeriodeId(1L)).thenReturn(List.of(
                note(101L, 11L, 1L, "11.00", "1.00"),
                note(102L, 11L, 1L, "8.00", "1.00")));
        stubberMatieres();
    }

    @Test
    void apercuCalculeMoyennesRangsDecisionsEtCredits() {
        stubberPerimetreAdmin();
        stubberScenarioPrincipal();
        when(deliberations.existsByClasseIdAndPeriodeIdAndStatut(1L, 2L, Deliberation.VALIDE)).thenReturn(false);

        ApiDtosV3.DeliberationVue vue = service.apercu(admin, 1L, 2L);

        assertEquals(4, vue.resultats().size());
        ApiDtosV3.DeliberationResultat r1 = vue.resultats().get(0);
        assertEquals(101L, r1.eleveId());
        assertEquals("12.00", r1.moyenne().toPlainString());
        assertEquals(1, r1.rang());
        assertEquals(2, r1.creditsObtenus());
        assertEquals(2, r1.creditsTotal());
        assertEquals("Assez bien", r1.mention());
        assertEquals("ADIS", r1.decision());
        assertNull(r1.conseilIa());

        ApiDtosV3.DeliberationResultat r2 = vue.resultats().get(1);
        assertEquals(102L, r2.eleveId());
        assertEquals("9.75", r2.moyenne().toPlainString());
        assertEquals(2, r2.creditsObtenus());
        assertEquals(4, r2.creditsTotal());
        assertEquals("REDOUBLANT", r2.decision());
        assertEquals("Passage exceptionnel envisageable : progression de 1.75 points constatee sur la periode precedente.",
                r2.conseilIa());

        assertEquals("AJOURNE", vue.resultats().get(2).decision());
        assertEquals(3, vue.resultats().get(2).rang());
        assertEquals("EXCLU", vue.resultats().get(3).decision());
        assertTrue(vue.resultats().get(3).conseilIa().startsWith("Accompagnement pedagogique renforce"));

        assertEquals(1, vue.resume().admis());
        assertEquals(1, vue.resume().redoublants());
        assertEquals(1, vue.resume().ajournes());
        assertEquals(1, vue.resume().exclus());
        assertTrue(!vue.statutValide());
    }

    @Test
    void rangsExAequoPartagentLeMemeRang() {
        stubberPerimetreAdmin();
        Eleve e3 = new Eleve(); e3.id = 103L; e3.nom = "Dubois"; e3.prenom = "Marc"; e3.classeId = 1L;
        when(eleves.findByClasseIdOrderByNomAscPrenomAsc(1L)).thenReturn(List.of(e1, e3, e2));
        when(notes.findByPeriodeId(2L)).thenReturn(List.of(
                note(101L, 11L, 2L, "12.00", "1.00"), note(101L, 11L, 2L, "12.00", "1.00"),
                note(103L, 11L, 2L, "12.00", "1.00"), note(103L, 11L, 2L, "12.00", "1.00"),
                note(102L, 11L, 2L, "9.00", "1.00")));
        when(notes.findByPeriodeId(1L)).thenReturn(List.of());
        stubberMatieres();
        when(deliberations.existsByClasseIdAndPeriodeIdAndStatut(1L, 2L, Deliberation.VALIDE)).thenReturn(false);

        ApiDtosV3.DeliberationVue vue = service.apercu(admin, 1L, 2L);

        assertEquals(1, vue.resultats().get(0).rang());
        assertEquals(1, vue.resultats().get(1).rang());
        assertEquals(3, vue.resultats().get(2).rang());
    }

    @Test
    void sansNotesRetourneVueVide() {
        stubberPerimetreAdmin();
        when(eleves.findByClasseIdOrderByNomAscPrenomAsc(1L)).thenReturn(List.of(e1));
        when(notes.findByPeriodeId(2L)).thenReturn(List.of());

        ApiDtosV3.DeliberationVue vue = service.apercu(admin, 1L, 2L);

        assertTrue(vue.resultats().isEmpty());
        assertEquals(0, vue.resume().admis());
    }

    @Test
    void professeurHorsClasseDonne404() {
        when(perimetre.estAdmin(prof)).thenReturn(false);
        when(perimetre.professeurEnseigneClasse(prof, 1L)).thenReturn(false);

        ErreurHttp e = assertThrows(ErreurHttp.class, () -> service.apercu(prof, 1L, 2L));
        assertEquals(HttpStatus.NOT_FOUND, e.getStatusCode());
    }

    @Test
    void validationEstReserveeALaDirection() {
        when(perimetre.estAdmin(prof)).thenReturn(false);
        when(perimetre.professeurEnseigneClasse(prof, 1L)).thenReturn(true);

        ErreurHttp e = assertThrows(ErreurHttp.class, () -> service.valider(prof, 1L, 2L, null));
        assertEquals(HttpStatus.FORBIDDEN, e.getStatusCode());
    }

    @Test
    void validationSansNotesDonne409() {
        stubberPerimetreAdmin();
        when(eleves.findByClasseIdOrderByNomAscPrenomAsc(1L)).thenReturn(List.of(e1));
        when(notes.findByPeriodeId(2L)).thenReturn(List.of());

        ErreurHttp e = assertThrows(ErreurHttp.class, () -> service.valider(admin, 1L, 2L, null));
        assertEquals(HttpStatus.CONFLICT, e.getStatusCode());
    }

    @Test
    void validationPersisteLesResultats() {
        stubberPerimetreAdmin();
        stubberScenarioPrincipal();
        when(deliberations.findByClasseIdAndPeriodeId(1L, 2L)).thenReturn(Optional.empty());
        when(deliberations.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(resultats.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ApiDtosV3.DeliberationVue vue = service.valider(admin, 1L, 2L, null);

        assertTrue(vue.statutValide());
        org.mockito.Mockito.verify(resultats).deleteByDeliberationId(null);
        org.mockito.Mockito.verify(resultats, org.mockito.Mockito.times(4)).save(any());
    }

    @Test
    void mentionSelonLaMoyenne() {
        assertEquals("Tres bien", DeliberationService.mention(new BigDecimal("16.00")));
        assertEquals("Bien", DeliberationService.mention(new BigDecimal("14.50")));
        assertEquals("Assez bien", DeliberationService.mention(new BigDecimal("12.00")));
        assertEquals("Passable", DeliberationService.mention(new BigDecimal("10.25")));
        assertEquals("Insuffisant", DeliberationService.mention(new BigDecimal("9.99")));
    }
}
