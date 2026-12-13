package fr.scolaria.service;

import fr.scolaria.depot.EleveRepository;
import fr.scolaria.depot.EnseignementRepository;
import fr.scolaria.depot.ParentRepository;
import fr.scolaria.depot.ProfesseurRepository;
import fr.scolaria.depot.UtilisateurRepository;
import fr.scolaria.entite.Eleve;
import fr.scolaria.entite.Parent;
import fr.scolaria.entite.Professeur;
import fr.scolaria.entite.Utilisateur;
import fr.scolaria.erreur.ErreurHttp;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/** Perimetre d'acces : le socle anti-IDOR. */
class PerimetreAccesServiceTest {

    private UtilisateurRepository utilisateurs;
    private ProfesseurRepository professeurs;
    private ParentRepository parents;
    private EleveRepository eleves;
    private EnseignementRepository enseignements;
    private PerimetreAccesService service;

    private Eleve eleveA;
    private Eleve eleveB;
    private Parent parentRow;

    @BeforeEach
    void installer() {
        utilisateurs = Mockito.mock(UtilisateurRepository.class);
        professeurs = Mockito.mock(ProfesseurRepository.class);
        parents = Mockito.mock(ParentRepository.class);
        eleves = Mockito.mock(EleveRepository.class);
        enseignements = Mockito.mock(EnseignementRepository.class);
        service = new PerimetreAccesService(utilisateurs, professeurs, parents, eleves, enseignements);

        eleveA = new Eleve();
        eleveA.id = 1L;
        eleveA.classeId = 1L;
        eleveA.utilisateurId = 17L;
        eleveB = new Eleve();
        eleveB.id = 2L;
        eleveB.classeId = 2L;
        eleveB.utilisateurId = null;
        parentRow = new Parent();
        parentRow.id = 5L;
    }

    @AfterEach
    void nettoyer() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void courantRetourneLUtilisateurAuthentifie() {
        Utilisateur u = new Utilisateur();
        u.id = 1L;
        u.role = Utilisateur.ADMIN;
        when(utilisateurs.findById(1L)).thenReturn(Optional.of(u));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("1", null, List.of()));
        assertSame(u, service.courant());
    }

    @Test
    void sansAuthentificationCourantEstRefuse() {
        assertThrows(ResponseStatusException.class, () -> service.courant());
    }

    @Test
    void estAdminReconnaitLeRole() {
        Utilisateur admin = new Utilisateur();
        admin.role = Utilisateur.ADMIN;
        Utilisateur autre = new Utilisateur();
        autre.role = Utilisateur.PARENT;
        assertTrue(service.estAdmin(admin));
        assertFalse(service.estAdmin(autre));
    }

    @Test
    void eleveInconnuDonne404() {
        when(eleves.findById(99L)).thenReturn(Optional.empty());
        ResponseStatusException e = assertThrows(ResponseStatusException.class, () -> service.eleveOu404(99L));
        assertEquals(HttpStatus.NOT_FOUND, e.getStatusCode());
        assertEquals(PerimetreAccesService.INTROUVABLE, e.getReason());
    }

    @Test
    void unEleveNeVoitQueLuiMeme() {
        Utilisateur compte = new Utilisateur();
        compte.id = 17L;
        compte.role = Utilisateur.ELEVE;
        assertDoesNotThrow(() -> service.exigerEleveVisible(compte, eleveA));
        Utilisateur autreCompte = new Utilisateur();
        autreCompte.id = 18L;
        autreCompte.role = Utilisateur.ELEVE;
        assertThrows(ResponseStatusException.class, () -> service.exigerEleveVisible(autreCompte, eleveA));
    }

    @Test
    void unParentVoitSesEnfantsSeulement() {
        Utilisateur compte = new Utilisateur();
        compte.id = 11L;
        compte.role = Utilisateur.PARENT;
        when(parents.findByUtilisateurId(11L)).thenReturn(Optional.of(parentRow));
        when(eleves.enfantsDeParent(5L)).thenReturn(List.of(eleveA));
        assertDoesNotThrow(() -> service.exigerEleveVisible(compte, eleveA));
        Eleve etranger = new Eleve();
        etranger.id = 50L;
        etranger.classeId = 7L;
        assertThrows(ResponseStatusException.class, () -> service.exigerEleveVisible(compte, etranger));
    }

    @Test
    void unAdminVoitTout() {
        Utilisateur admin = new Utilisateur();
        admin.id = 1L;
        admin.role = Utilisateur.ADMIN;
        assertDoesNotThrow(() -> service.exigerEleveVisible(admin, eleveB));
    }

    @Test
    void unProfesseurVoitLesElevesDeSesClasses() {
        Utilisateur compte = new Utilisateur();
        compte.id = 3L;
        compte.role = Utilisateur.PROFESSEUR;
        Professeur prof = new Professeur();
        prof.id = 2L;
        when(professeurs.findByUtilisateurId(3L)).thenReturn(Optional.of(prof));
        when(enseignements.existsByProfesseurIdAndClasseId(2L, 1L)).thenReturn(true);
        when(enseignements.existsByProfesseurIdAndClasseId(2L, 2L)).thenReturn(false);
        assertDoesNotThrow(() -> service.exigerEleveVisible(compte, eleveA));
        assertThrows(ResponseStatusException.class, () -> service.exigerEleveVisible(compte, eleveB));
    }

    @Test
    void lesElevesAccessiblesDunParentSontSesEnfants() {
        Utilisateur compte = new Utilisateur();
        compte.id = 11L;
        compte.role = Utilisateur.PARENT;
        when(parents.findByUtilisateurId(11L)).thenReturn(Optional.of(parentRow));
        when(eleves.enfantsDeParent(5L)).thenReturn(List.of(eleveA));
        List<Eleve> accessibles = service.elevesAccessibles(compte);
        assertEquals(1, accessibles.size());
        assertEquals(1L, accessibles.get(0).id);
    }

    @Test
    void lesClassesAccessiblesPourUnProfesseurViennentDeSesEnseignements() {
        Utilisateur compte = new Utilisateur();
        compte.id = 3L;
        compte.role = Utilisateur.PROFESSEUR;
        Professeur prof = new Professeur();
        prof.id = 2L;
        fr.scolaria.entite.Enseignement e1 = new fr.scolaria.entite.Enseignement();
        e1.classeId = 1L;
        fr.scolaria.entite.Enseignement e2 = new fr.scolaria.entite.Enseignement();
        e2.classeId = 4L;
        when(professeurs.findByUtilisateurId(3L)).thenReturn(Optional.of(prof));
        when(enseignements.findByProfesseurId(2L)).thenReturn(List.of(e1, e2));
        List<Long> classes = service.classeIdsDuProfesseur(2L);
        assertEquals(List.of(1L, 4L), classes);
    }

    @Test
    void unProfesseurQuiNEnseignePasUneClasseEstRefuse() {
        Utilisateur compte = new Utilisateur();
        compte.id = 3L;
        compte.role = Utilisateur.PROFESSEUR;
        when(professeurs.findByUtilisateurId(3L)).thenReturn(Optional.empty());
        assertFalse(service.professeurEnseigneClasse(compte, 1L));
    }
}
