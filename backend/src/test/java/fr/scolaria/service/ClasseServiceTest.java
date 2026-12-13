package fr.scolaria.service;

import fr.scolaria.api.ApiDtos;
import fr.scolaria.depot.ClasseRepository;
import fr.scolaria.depot.EleveRepository;
import fr.scolaria.depot.ProfesseurRepository;
import fr.scolaria.depot.UtilisateurRepository;
import fr.scolaria.entite.Classe;
import fr.scolaria.entite.Eleve;
import fr.scolaria.entite.Professeur;
import fr.scolaria.entite.Utilisateur;
import fr.scolaria.erreur.ErreurHttp;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

/** Classes : vue avec effectif et detail avec portee. */
class ClasseServiceTest {

    private ClasseRepository classes;
    private EleveRepository eleves;
    private ProfesseurRepository professeurs;
    private UtilisateurRepository utilisateurs;
    private PerimetreAccesService perimetre;
    private ClasseService service;

    private Utilisateur admin;
    private Utilisateur prof;
    private Classe sixeA;

    @BeforeEach
    void installer() {
        classes = Mockito.mock(ClasseRepository.class);
        eleves = Mockito.mock(EleveRepository.class);
        professeurs = Mockito.mock(ProfesseurRepository.class);
        utilisateurs = Mockito.mock(UtilisateurRepository.class);
        perimetre = Mockito.mock(PerimetreAccesService.class);
        AuditLogService audit = Mockito.mock(AuditLogService.class);
        service = new ClasseService(classes, eleves, professeurs, utilisateurs, perimetre, audit);

        admin = new Utilisateur();
        admin.id = 1L;
        admin.role = Utilisateur.ADMIN;
        prof = new Utilisateur();
        prof.id = 3L;
        prof.role = Utilisateur.PROFESSEUR;

        sixeA = new Classe();
        sixeA.id = 1L;
        sixeA.libelle = "6e A";
        sixeA.niveau = "6e";
        sixeA.anneeScolaire = "2025-2026";
        sixeA.professeurPrincipalId = 1L;
        when(classes.findById(1L)).thenReturn(Optional.of(sixeA));

        Professeur principal = new Professeur();
        principal.id = 1L;
        principal.utilisateurId = 2L;
        when(professeurs.findById(1L)).thenReturn(Optional.of(principal));
        Utilisateur uPrincipal = new Utilisateur();
        uPrincipal.id = 2L;
        uPrincipal.nom = "Marchand";
        uPrincipal.prenom = "Sophie";
        when(utilisateurs.findById(2L)).thenReturn(Optional.of(uPrincipal));
        lenient().when(eleves.countByClasseId(1L)).thenReturn(25L);
    }

    @Test
    void laListeExposeLibelleNiveauEffectifEtPrincipal() {
        when(classes.findAllByOrderByLibelleAsc()).thenReturn(List.of(sixeA));
        List<ApiDtos.ClasseVue> vues = service.liste();
        assertEquals(1, vues.size());
        assertEquals("6e A", vues.get(0).libelle());
        assertEquals(25L, vues.get(0).effectif());
        assertEquals("Marchand", vues.get(0).professeurPrincipal().nom());
    }

    @Test
    void leDetailAdminMontreLesEleves() {
        Eleve e = new Eleve();
        e.id = 1L;
        e.nom = "Durand";
        e.prenom = "Léo";
        when(eleves.findByClasseIdOrderByNomAscPrenomAsc(1L)).thenReturn(List.of(e));
        ApiDtos.ClasseDetailVue detail = service.detail(1L, admin);
        assertEquals(1, detail.eleves().size());
        assertEquals("Durand", detail.eleves().get(0).nom());
    }

    @Test
    void unProfesseurHorsClasseEstRefuse() {
        when(perimetre.professeurEnseigneClasse(prof, 1L)).thenReturn(false);
        ResponseStatusException e = assertThrows(ErreurHttp.class, () -> service.detail(1L, prof));
        assertEquals(HttpStatus.NOT_FOUND, e.getStatusCode());
    }

    @Test
    void unProfesseurDeLaClasseVoitLeDetail() {
        when(perimetre.professeurEnseigneClasse(prof, 1L)).thenReturn(true);
        when(eleves.findByClasseIdOrderByNomAscPrenomAsc(1L)).thenReturn(List.of());
        ApiDtos.ClasseDetailVue detail = service.detail(1L, prof);
        assertEquals("6e A", detail.libelle());
    }

    @Test
    void unLibelleDejaPrisDonne409() {
        when(classes.findByLibelle("6e A")).thenReturn(Optional.of(sixeA));
        ResponseStatusException e = assertThrows(ErreurHttp.class, () ->
                service.creer(new ApiDtos.ClasseRequete("6e A", "6e", "2025-2026", null), admin, null));
        assertEquals(HttpStatus.CONFLICT, e.getStatusCode());
    }

    @Test
    void creationAvecProfesseurPrincipalInconnuDonne404() {
        when(classes.findByLibelle("6e C")).thenReturn(Optional.empty());
        when(professeurs.findById(77L)).thenReturn(Optional.empty());
        assertThrows(ErreurHttp.class, () ->
                service.creer(new ApiDtos.ClasseRequete("6e C", "6e", "2025-2026", 77L), admin, null));
    }
}
