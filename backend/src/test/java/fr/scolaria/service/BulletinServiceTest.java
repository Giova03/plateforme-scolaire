package fr.scolaria.service;

import fr.scolaria.api.ApiDtos;
import fr.scolaria.depot.ClasseRepository;
import fr.scolaria.depot.EnseignementRepository;
import fr.scolaria.depot.MatiereRepository;
import fr.scolaria.depot.NoteRepository;
import fr.scolaria.depot.PeriodeRepository;
import fr.scolaria.depot.ProfesseurRepository;
import fr.scolaria.depot.UtilisateurRepository;
import fr.scolaria.entite.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

/** Algorithme du bulletin : moyennes ponderees, HALF_UP, exclusions. */
class BulletinServiceTest {

    private NoteRepository notes;
    private EnseignementRepository enseignements;
    private MatiereRepository matieres;
    private ProfesseurRepository professeurs;
    private UtilisateurRepository utilisateurs;
    private ClasseRepository classes;
    private PerimetreAccesService perimetre;
    private BulletinService service;

    private final Eleve eleve = new Eleve();
    private final Periode periode = new Periode();

    @BeforeEach
    void installer() {
        notes = Mockito.mock(NoteRepository.class);
        enseignements = Mockito.mock(EnseignementRepository.class);
        matieres = Mockito.mock(MatiereRepository.class);
        professeurs = Mockito.mock(ProfesseurRepository.class);
        utilisateurs = Mockito.mock(UtilisateurRepository.class);
        classes = Mockito.mock(ClasseRepository.class);
        PeriodeRepository periodes = Mockito.mock(PeriodeRepository.class);
        perimetre = Mockito.mock(PerimetreAccesService.class);

        eleve.id = 5L;
        eleve.prenom = "Emma";
        eleve.nom = "Martin";
        eleve.classeId = 2L;
        periode.id = 1L;
        periode.libelle = "1er trimestre";
        periode.anneeScolaire = "2025-2026";

        Classe classe = new Classe();
        classe.id = 2L;
        classe.libelle = "6e B";

        when(perimetre.eleveOu404(5L)).thenReturn(eleve);
        lenient().doNothing().when(perimetre).exigerEleveVisible(any(), any());
        when(classes.findById(2L)).thenReturn(Optional.of(classe));
        when(periodes.findById(1L)).thenReturn(Optional.of(periode));

        ReferentielService referentiel = new ReferentielService(matieres, periodes);
        service = new BulletinService(notes, enseignements, matieres, professeurs, utilisateurs,
                classes, referentiel, perimetre);

        Matiere math = new Matiere();
        math.id = 1L;
        math.libelle = "Mathématiques";
        Matiere francais = new Matiere();
        francais.id = 2L;
        francais.libelle = "Français";
        when(matieres.findById(1L)).thenReturn(Optional.of(math));
        when(matieres.findById(2L)).thenReturn(Optional.of(francais));

        Professeur prof = new Professeur();
        prof.id = 2L;
        prof.utilisateurId = 3L;
        Utilisateur uProf = new Utilisateur();
        uProf.id = 3L;
        uProf.nom = "Marchand";
        uProf.prenom = "Sophie";
        when(professeurs.findById(2L)).thenReturn(Optional.of(prof));
        when(utilisateurs.findById(3L)).thenReturn(Optional.of(uProf));

        Enseignement ensMath = new Enseignement();
        ensMath.id = 10L;
        ensMath.matiereId = 1L;
        ensMath.professeurId = 2L;
        ensMath.classeId = 2L;
        Enseignement ensFrancais = new Enseignement();
        ensFrancais.id = 11L;
        ensFrancais.matiereId = 2L;
        ensFrancais.professeurId = 2L;
        ensFrancais.classeId = 2L;
        when(enseignements.findById(10L)).thenReturn(Optional.of(ensMath));
        when(enseignements.findById(11L)).thenReturn(Optional.of(ensFrancais));
    }

    private Note note(Long ens, String valeur, String coef) {
        Note n = new Note();
        n.id = (long) (notesAll.size() + 1);
        n.eleveId = 5L;
        n.enseignementId = ens;
        n.periodeId = 1L;
        n.valeur = new BigDecimal(valeur);
        n.coefficient = new BigDecimal(coef);
        n.intitule = "Devoir";
        n.dateNote = LocalDate.of(2025, 10, 10);
        notesAll.add(n);
        return n;
    }

    private final List<Note> notesAll = new java.util.ArrayList<>();

    private ApiDtos.BulletinVue bulletin() {
        when(notes.findByEleveIdAndPeriodeId(eq(5L), eq(1L))).thenReturn(List.copyOf(notesAll));
        return service.bulletin(new Utilisateur(), 5L, 1L);
    }

    @Test
    void deuxMatieresAvecMoyenneGeneraleExacte() {
        note(10L, "14", "2");
        note(10L, "8", "1");      // math : (28+8)/3 = 12.00, coef 3
        note(11L, "10", "1");     // francais : 10.00, coef 1
        ApiDtos.BulletinVue b = bulletin();
        assertEquals(new BigDecimal("12.00"), b.lignes().get(1).moyenneMatiere());
        assertEquals(new BigDecimal("3.00"), b.lignes().get(1).sommeCoefficients());
        assertEquals(new BigDecimal("10.00"), b.lignes().get(0).moyenneMatiere());
        assertEquals(new BigDecimal("11.50"), b.moyenneGenerale());
    }

    @Test
    void arrondiHalfUpSurLaMoyenneMatiere() {
        note(10L, "14", "1");
        note(10L, "15", "1");
        note(10L, "14.25", "1");  // 43.25/3 = 14.4166... -> 14.42
        ApiDtos.BulletinVue b = bulletin();
        assertEquals(new BigDecimal("14.42"), b.lignes().get(0).moyenneMatiere());
        assertEquals(new BigDecimal("14.42"), b.moyenneGenerale());
    }

    @Test
    void lesMatiereSansNoteSontExclues() {
        note(10L, "14", "1");     // francais sans note : pas de ligne
        ApiDtos.BulletinVue b = bulletin();
        assertEquals(1, b.lignes().size());
        assertEquals("Mathématiques", b.lignes().get(0).matiere().libelle());
    }

    @Test
    void aucuneNoteDonneMoyenneNulle() {
        ApiDtos.BulletinVue b = bulletin();
        assertTrue(b.lignes().isEmpty());
        assertNull(b.moyenneGenerale());
    }

    @Test
    void lesLignesSontTrieesParMatiere() {
        note(11L, "12", "1");
        note(10L, "14", "1");
        ApiDtos.BulletinVue b = bulletin();
        assertEquals("Français", b.lignes().get(0).matiere().libelle());
        assertEquals("Mathématiques", b.lignes().get(1).matiere().libelle());
    }

    @Test
    void leBulletinPorteEleveEtPeriode() {
        note(10L, "14", "1");
        ApiDtos.BulletinVue b = bulletin();
        assertEquals("Emma", b.eleve().prenom());
        assertEquals("6e B", b.eleve().classe().libelle());
        assertEquals("1er trimestre", b.periode().libelle());
    }
}
