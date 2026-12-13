package fr.scolaria.service;

import fr.scolaria.api.ApiDtos;
import fr.scolaria.depot.ClasseRepository;
import fr.scolaria.depot.EleveRepository;
import fr.scolaria.depot.ProfesseurRepository;
import fr.scolaria.depot.UtilisateurRepository;
import fr.scolaria.entite.Classe;
import fr.scolaria.entite.Eleve;
import fr.scolaria.entite.Utilisateur;
import fr.scolaria.erreur.ErreurHttp;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/** Eleves : creation validee et portee des listes. */
class EleveServiceTest {

    private EleveRepository eleves;
    private ClasseRepository classes;
    private PerimetreAccesService perimetre;
    private PasswordEncoder encodeur;
    private EleveService service;

    private Utilisateur admin;
    private Utilisateur parent;

    @BeforeEach
    void installer() {
        eleves = Mockito.mock(EleveRepository.class);
        classes = Mockito.mock(ClasseRepository.class);
        UtilisateurRepository utilisateurs = Mockito.mock(UtilisateurRepository.class);
        ProfesseurRepository professeurs = Mockito.mock(ProfesseurRepository.class);
        perimetre = Mockito.mock(PerimetreAccesService.class);
        AuditLogService audit = Mockito.mock(AuditLogService.class);
        encodeur = Mockito.mock(PasswordEncoder.class);
        service = new EleveService(eleves, classes, utilisateurs, professeurs, perimetre, audit, encodeur);

        admin = new Utilisateur();
        admin.id = 1L;
        admin.role = Utilisateur.ADMIN;
        parent = new Utilisateur();
        parent.id = 11L;
        parent.role = Utilisateur.PARENT;

        Classe c1 = new Classe();
        c1.id = 1L;
        c1.libelle = "6e A";
        when(classes.findById(1L)).thenReturn(Optional.of(c1));
    }

    @Test
    void creationSimpleReussie() {
        when(eleves.save(any())).thenAnswer(inv -> {
            Eleve e = inv.getArgument(0);
            e.id = 250L;
            return e;
        });
        ApiDtos.EleveVue vue = service.creer(
                new ApiDtos.EleveRequete("Alice", "Dubois", null, "F", 1L, null, null), admin, null);
        assertEquals("Alice", vue.prenom());
        assertEquals("6e A", vue.classe().libelle());
    }

    @Test
    void classeInconnueDonne404() {
        ResponseStatusException e = assertThrows(ErreurHttp.class, () ->
                service.creer(new ApiDtos.EleveRequete("Alice", "Dubois", null, "F", 99L, null, null),
                        admin, null));
        assertEquals(HttpStatus.NOT_FOUND, e.getStatusCode());
    }

    @Test
    void sexeInvalideEstRefuse() {
        assertThrows(ErreurHttp.class, () ->
                service.creer(new ApiDtos.EleveRequete("Alice", "Dubois", null, "X", 1L, null, null),
                        admin, null));
    }

    @Test
    void compteEleveSansMotDePasseValideEstRefuse() {
        assertThrows(ErreurHttp.class, () ->
                service.creer(new ApiDtos.EleveRequete("Alice", "Dubois", null, "F", 1L,
                        "alice.dubois@eleve.scolaria.fr", "court"), admin, null));
    }

    @Test
    void listeParentFiltreeParClasse() {
        Eleve e1 = eleve(1L, 1L);
        Eleve e2 = eleve(2L, 2L);
        Eleve e3 = eleve(3L, 3L);
        when(perimetre.elevesAccessibles(parent)).thenReturn(List.of(e1, e2, e3));
        ApiDtos.PageReponse<ApiDtos.EleveVue> page = service.liste(parent, 2L, "", 0, 20);
        assertEquals(1, page.total());
        assertEquals("Dupont2", page.contenu().get(0).nom());
    }

    @Test
    void rechercheParNomDansLePerimetre() {
        Eleve e1 = eleve(1L, 1L);
        when(perimetre.elevesAccessibles(parent)).thenReturn(List.of(e1));
        ApiDtos.PageReponse<ApiDtos.EleveVue> page = service.liste(parent, null, "Dupont1", 0, 20);
        assertEquals(1, page.total());
        page = service.liste(parent, null, "inexistant", 0, 20);
        assertEquals(0, page.total());
    }

    private static Eleve eleve(long id, long classe) {
        Eleve e = new Eleve();
        e.id = id;
        e.classeId = classe;
        e.prenom = "Prenom" + id;
        e.nom = "Dupont" + id;
        return e;
    }
}
