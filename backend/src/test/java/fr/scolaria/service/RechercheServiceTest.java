package fr.scolaria.service;

import fr.scolaria.api.ApiDtosV3;
import fr.scolaria.depot.ClasseRepository;
import fr.scolaria.depot.EleveRepository;
import fr.scolaria.depot.NoteRepository;
import fr.scolaria.depot.PaiementRepository;
import fr.scolaria.depot.UtilisateurRepository;
import fr.scolaria.entite.Classe;
import fr.scolaria.entite.Eleve;
import fr.scolaria.entite.Note;
import fr.scolaria.entite.Parent;
import fr.scolaria.entite.Professeur;
import fr.scolaria.entite.Utilisateur;
import fr.scolaria.erreur.ErreurHttp;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

/** Recherche globale : scellement au perimetre, longueur minimale, categories par role. */
@ExtendWith(MockitoExtension.class)
class RechercheServiceTest {

    private static final PageRequest LIMITE = PageRequest.of(0, 6);

    @Mock private EleveRepository eleves;
    @Mock private ClasseRepository classes;
    @Mock private UtilisateurRepository utilisateurs;
    @Mock private NoteRepository notes;
    @Mock private PaiementRepository paiements;
    @Mock private PerimetreAccesService perimetre;

    private RechercheService service;
    private Utilisateur admin;
    private Utilisateur prof;
    private Utilisateur parent;
    private Eleve leo;
    private Classe classe;

    @BeforeEach
    void installer() {
        service = new RechercheService(eleves, classes, utilisateurs, notes, paiements, perimetre);
        admin = new Utilisateur(); admin.id = 1L; admin.role = Utilisateur.ADMIN;
        prof = new Utilisateur(); prof.id = 2L; prof.role = Utilisateur.PROFESSEUR;
        parent = new Utilisateur(); parent.id = 3L; parent.role = Utilisateur.PARENT;
        leo = new Eleve(); leo.id = 101L; leo.nom = "Colin"; leo.prenom = "Leo"; leo.classeId = 1L;
        classe = new Classe(); classe.id = 1L; classe.libelle = "6e A"; classe.niveau = "6e"; classe.anneeScolaire = "2025-2026";
        lenient().when(classes.findById(1L)).thenReturn(Optional.of(classe));
    }

    @Test
    void requeteTropCourteDonne400() {
        ErreurHttp e = assertThrows(ErreurHttp.class, () -> service.rechercher(admin, "a"));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatusCode());
        assertThrows(ErreurHttp.class, () -> service.rechercher(admin, "  "));
    }

    @Test
    void adminChercheDansToutesLesCategories() {
        when(perimetre.estAdmin(admin)).thenReturn(true);
        when(eleves.rechercherTous("leo", LIMITE)).thenReturn(List.of(leo));
        when(classes.rechercher("leo", LIMITE)).thenReturn(List.of());
        Utilisateur parentTrouve = new Utilisateur();
        parentTrouve.id = 11L; parentTrouve.role = Utilisateur.PARENT;
        parentTrouve.nom = "Colin"; parentTrouve.prenom = "Marceline"; parentTrouve.email = "marceline.colin@scolaria.fr";
        when(utilisateurs.rechercher("leo", null, LIMITE))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(parentTrouve)));
        Note noteTrouvee = new Note();
        noteTrouvee.id = 50L; noteTrouvee.intitule = "Controle sur Leo le lion"; noteTrouvee.dateNote = java.time.LocalDate.of(2025, 10, 2);
        when(notes.rechercherParIntitule("leo", LIMITE)).thenReturn(List.of(noteTrouvee));
        when(paiements.findByReferenceContainingIgnoreCase("leo", LIMITE)).thenReturn(List.of());

        List<ApiDtosV3.ResultatRecherche> resultats = service.rechercher(admin, "  leo  ");

        assertEquals(3, resultats.size());
        assertEquals("ELEVE", resultats.get(0).type());
        assertEquals("Leo Colin", resultats.get(0).titre());
        assertEquals("Eleve — 6e A", resultats.get(0).sousTitre());
        assertEquals("PARENT", resultats.get(1).type());
        assertEquals("NOTE", resultats.get(2).type());
    }

    @Test
    void professeurScelleAuxClassesDeSesEnseignements() {
        when(perimetre.estAdmin(prof)).thenReturn(false);
        Professeur p = new Professeur(); p.id = 9L;
        when(perimetre.professeurDe(2L)).thenReturn(p);
        when(perimetre.classeIdsDuProfesseur(9L)).thenReturn(List.of(1L));
        when(eleves.rechercherDansClasses(List.of(1L), "leo", LIMITE)).thenReturn(List.of(leo));
        Classe autre = new Classe(); autre.id = 9L; autre.libelle = "Tle A"; autre.niveau = "Tle";
        when(classes.rechercher("leo", LIMITE)).thenReturn(List.of(classe, autre));

        List<ApiDtosV3.ResultatRecherche> resultats = service.rechercher(prof, "leo");

        assertEquals(2, resultats.size());
        assertEquals("ELEVE", resultats.get(0).type());
        assertEquals("CLASSE", resultats.get(1).type());
        assertEquals("6e A", resultats.get(1).titre());
    }

    @Test
    void parentNeVoitQueSesEnfants() {
        when(perimetre.estAdmin(parent)).thenReturn(false);
        Parent p = new Parent(); p.id = 5L;
        when(perimetre.parentDe(3L)).thenReturn(p);
        Eleve autre = new Eleve(); autre.id = 200L; autre.nom = "Dupont"; autre.prenom = "Leo"; autre.classeId = 7L;
        when(perimetre.enfantsDuParent(5L)).thenReturn(List.of(leo, autre));

        List<ApiDtosV3.ResultatRecherche> resultats = service.rechercher(parent, "colin");

        assertEquals(1, resultats.size());
        assertEquals(101L, resultats.get(0).id().longValue());
    }

    @Test
    void eleveNeVoitQueLuiMeme() {
        Utilisateur eleve = new Utilisateur(); eleve.id = 17L; eleve.role = Utilisateur.ELEVE;
        when(perimetre.estAdmin(eleve)).thenReturn(false);
        when(eleves.findByUtilisateurId(17L)).thenReturn(Optional.of(leo));

        assertTrue(service.rechercher(eleve, "leo").size() == 1);
        assertTrue(service.rechercher(eleve, "dupont").isEmpty());
    }

    @Test
    void valeurNumeriqueInutileNeCassePasLeService() {
        when(perimetre.estAdmin(admin)).thenReturn(true);
        when(eleves.rechercherTous("12.5", LIMITE)).thenReturn(List.of());
        when(classes.rechercher("12.5", LIMITE)).thenReturn(List.of());
        when(utilisateurs.rechercher("12.5", null, LIMITE))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of()));
        when(notes.rechercherParIntitule("12.5", LIMITE)).thenReturn(List.of());
        when(paiements.findByReferenceContainingIgnoreCase("12.5", LIMITE)).thenReturn(List.of());

        assertTrue(service.rechercher(admin, "12.5").isEmpty());
    }
}
