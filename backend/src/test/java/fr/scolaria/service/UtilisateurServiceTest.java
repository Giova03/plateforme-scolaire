package fr.scolaria.service;

import fr.scolaria.api.ApiDtos;
import fr.scolaria.depot.ProfesseurRepository;
import fr.scolaria.depot.UtilisateurRepository;
import fr.scolaria.entite.Professeur;
import fr.scolaria.entite.Utilisateur;
import fr.scolaria.erreur.ErreurHttp;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Gestion des comptes (ADMIN). */
class UtilisateurServiceTest {

    private UtilisateurRepository utilisateurs;
    private ProfesseurRepository professeurs;
    private PasswordEncoder encodeur;
    private AuditLogService audit;
    private UtilisateurService service;

    private Utilisateur admin;

    @BeforeEach
    void installer() {
        utilisateurs = Mockito.mock(UtilisateurRepository.class);
        professeurs = Mockito.mock(ProfesseurRepository.class);
        encodeur = Mockito.mock(PasswordEncoder.class);
        audit = Mockito.mock(AuditLogService.class);
        service = new UtilisateurService(utilisateurs, professeurs, encodeur, audit);
        admin = new Utilisateur();
        admin.id = 1L;
        admin.role = Utilisateur.ADMIN;
    }

    @Test
    void creationReussieAvecProfesseurLie() {
        when(utilisateurs.countByEmailIgnoreCase("nouveauprof@scolaria.fr")).thenReturn(0L);
        when(encodeur.encode(any())).thenReturn("$2a$12$hash");
        when(utilisateurs.save(any())).thenAnswer(inv -> {
            Utilisateur u = inv.getArgument(0);
            u.id = 20L;
            return u;
        });
        ApiDtos.UtilisateurVue vue = service.creer(
                new ApiDtos.UtilisateurAdminRequete("nouveauprof@scolaria.fr", "MotDePasse123",
                        "Perrin", "Julien", Utilisateur.PROFESSEUR), admin, null);
        assertEquals(Utilisateur.PROFESSEUR, vue.role());
        verify(professeurs).save(any(Professeur.class));
    }

    @Test
    void emailDejaUtiliseDonne409() {
        when(utilisateurs.countByEmailIgnoreCase("existant@scolaria.fr")).thenReturn(1L);
        ResponseStatusException e = assertThrows(ErreurHttp.class, () ->
                service.creer(new ApiDtos.UtilisateurAdminRequete("existant@scolaria.fr",
                        "MotDePasse123", "A", "B", Utilisateur.PARENT), admin, null));
        assertEquals(HttpStatus.CONFLICT, e.getStatusCode());
    }

    @Test
    void motDePasseTropFaibleEstRefuse() {
        when(utilisateurs.countByEmailIgnoreCase("n@scolaria.fr")).thenReturn(0L);
        assertThrows(ErreurHttp.class, () ->
                service.creer(new ApiDtos.UtilisateurAdminRequete("n@scolaria.fr", "court",
                        "A", "B", Utilisateur.PARENT), admin, null));
    }

    @Test
    void roleInconnuEstRefuse() {
        assertThrows(ErreurHttp.class, () ->
                service.creer(new ApiDtos.UtilisateurAdminRequete("n@scolaria.fr", "MotDePasse123",
                        "A", "B", "CHEF"), admin, null));
    }

    @Test
    void autoSuppressionInterdite() {
        ResponseStatusException e = assertThrows(ErreurHttp.class, () ->
                service.supprimer(1L, admin, null));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatusCode());
    }

    @Test
    void suppressionDunAutreCompteReussie() {
        Utilisateur cible = new Utilisateur();
        cible.id = 5L;
        cible.email = "cible@scolaria.fr";
        when(utilisateurs.findById(5L)).thenReturn(java.util.Optional.of(cible));
        assertDoesNotThrow(() -> service.supprimer(5L, admin, null));
        verify(utilisateurs).delete(cible);
    }
}
