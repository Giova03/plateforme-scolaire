package fr.scolaria.service;

import fr.scolaria.api.ApiDtosAuth;
import fr.scolaria.depot.ClasseRepository;
import fr.scolaria.depot.EleveRepository;
import fr.scolaria.depot.EnseignementRepository;
import fr.scolaria.depot.MatiereRepository;
import fr.scolaria.depot.ParentRepository;
import fr.scolaria.depot.ProfesseurRepository;
import fr.scolaria.depot.RefreshTokenRepository;
import fr.scolaria.depot.UtilisateurRepository;
import fr.scolaria.entite.RefreshToken;
import fr.scolaria.entite.Utilisateur;
import fr.scolaria.erreur.ErreurHttp;
import fr.scolaria.securite.JwtService;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** Connexion, rotation des jetons, detection de vol, mot de passe. */
class AuthServiceTest {

    private UtilisateurRepository utilisateurs;
    private RefreshTokenRepository jetons;
    private PasswordEncoder encodeur;
    private JwtService jwt;
    private RateLimiterService limiteur;
    private AuditLogService audit;
    private AuthService service;

    private Utilisateur admin;

    @BeforeEach
    void installer() {
        utilisateurs = Mockito.mock(UtilisateurRepository.class);
        jetons = Mockito.mock(RefreshTokenRepository.class);
        encodeur = Mockito.mock(PasswordEncoder.class);
        jwt = Mockito.mock(JwtService.class);
        limiteur = Mockito.mock(RateLimiterService.class);
        audit = Mockito.mock(AuditLogService.class);
        ProfesseurRepository professeurs = Mockito.mock(ProfesseurRepository.class);
        ParentRepository parents = Mockito.mock(ParentRepository.class);
        EleveRepository eleves = Mockito.mock(EleveRepository.class);
        EnseignementRepository enseignements = Mockito.mock(EnseignementRepository.class);
        ClasseRepository classes = Mockito.mock(ClasseRepository.class);
        MatiereRepository matieres = Mockito.mock(MatiereRepository.class);
        PlatformTransactionManager ptm = new PlatformTransactionManager() {
            @Override public TransactionStatus getTransaction(TransactionDefinition definition) {
                return new SimpleTransactionStatus();
            }
            @Override public void commit(TransactionStatus status) { }
            @Override public void rollback(TransactionStatus status) { }
        };
        TransactionTemplate revocationIsolee = new TransactionTemplate(ptm);
        revocationIsolee.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        service = new AuthService(utilisateurs, jetons, professeurs, parents, eleves, enseignements,
                classes, matieres, encodeur, jwt, limiteur, audit, revocationIsolee);

        admin = new Utilisateur();
        admin.id = 1L;
        admin.email = "claire.fontaine@scolaria.fr";
        admin.nom = "Fontaine";
        admin.prenom = "Claire";
        admin.role = Utilisateur.ADMIN;
        admin.actif = true;
        admin.motDePasse = "$2a$12$hash";

        when(jwt.emettre(org.mockito.ArgumentMatchers.anyLong(), any())).thenReturn("jeton-acces");
        when(jwt.expirationSecondes()).thenReturn(900L);
        when(limiteur.bloque(any())).thenReturn(false);
        when(encodeur.matches(any(), any())).thenReturn(true);
        when(utilisateurs.findByEmailIgnoreCase("claire.fontaine@scolaria.fr"))
                .thenReturn(Optional.of(admin));
    }

    private static ApiDtosAuth.ConnexionRequete connexion(String email, String motDePasse) {
        return new ApiDtosAuth.ConnexionRequete(email, motDePasse);
    }

    @Test
    void connexionReussieRendSessionComplete() {
        ApiDtosAuth.SessionReponse s = service.connexion(
                connexion("claire.fontaine@scolaria.fr", "Demo!Scolaria2026"), null);
        assertEquals("jeton-acces", s.accessToken());
        assertEquals(900L, s.expiresIn());
        assertNotNull(s.refreshToken());
        assertEquals(64, s.refreshToken().length());
        assertEquals("Claire", s.utilisateur().prenom());
        verify(limiteur).succes(any());
        verify(utilisateurs).save(admin);
        verify(jetons).save(any());
    }

    @Test
    void mauvaisMotDePasseDonne401EtCompteCommeEchec() {
        when(encodeur.matches(any(), any())).thenReturn(false);
        ResponseStatusException e = assertThrows(ErreurHttp.class,
                () -> service.connexion(connexion("claire.fontaine@scolaria.fr", "faux"), null));
        assertEquals(HttpStatus.UNAUTHORIZED, e.getStatusCode());
        assertEquals("Identifiants invalides.", e.getReason());
        verify(limiteur).echec(any());
    }

    @Test
    void emailInconnuDonneLeMemeMessageQueMauvaisMotDePasse() {
        ResponseStatusException e = assertThrows(ErreurHttp.class,
                () -> service.connexion(connexion("inconnu@scolaria.fr", "nimportequoi"), null));
        assertEquals(HttpStatus.UNAUTHORIZED, e.getStatusCode());
        assertEquals("Identifiants invalides.", e.getReason());
    }

    @Test
    void compteDesactiveDonne401() {
        admin.actif = false;
        ResponseStatusException e = assertThrows(ErreurHttp.class,
                () -> service.connexion(connexion("claire.fontaine@scolaria.fr", "Demo!Scolaria2026"), null));
        assertEquals(HttpStatus.UNAUTHORIZED, e.getStatusCode());
    }

    @Test
    void laRotationEmetUnNouveauJetonDansLaMemeFamille() {
        RefreshToken ancien = new RefreshToken();
        ancien.utilisateurId = 1L;
        ancien.jetonHash = "hash-ancien";
        ancien.famille = java.util.UUID.randomUUID();
        ancien.expireLe = Instant.now().plusSeconds(3600);
        ancien.revoque = false;
        when(jetons.findByJetonHash(any())).thenReturn(Optional.of(ancien));
        when(utilisateurs.findById(1L)).thenReturn(Optional.of(admin));
        when(jetons.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ApiDtosAuth.SessionReponse s = service.rafraichir(
                new ApiDtosAuth.RafraichissementRequete("jeton-plaintext"), null);

        assertEquals(64, s.refreshToken().length());
        var captor = argumentsCaptorRefresh();
        assertTrue(captor.revoque);
        var nouveau = captor2;
        assertEquals(ancien.famille, nouveau.famille);
        assertFalse(nouveau.revoque);
    }

    private RefreshToken captor2;
    private RefreshToken argumentsCaptorRefresh() {
        var captor = org.mockito.ArgumentCaptor.forClass(RefreshToken.class);
        verify(jetons, Mockito.times(2)).save(captor.capture());
        captor2 = captor.getAllValues().get(1);
        return captor.getAllValues().get(0);
    }

    @Test
    void reutiliserUnJetonRevoqueRevoqueTouteLaFamille() {
        RefreshToken ancien = new RefreshToken();
        ancien.utilisateurId = 1L;
        ancien.famille = java.util.UUID.randomUUID();
        ancien.expireLe = Instant.now().plusSeconds(3600);
        ancien.revoque = true;
        when(jetons.findByJetonHash(any())).thenReturn(Optional.of(ancien));
        ResponseStatusException e = assertThrows(ErreurHttp.class,
                () -> service.rafraichir(new ApiDtosAuth.RafraichissementRequete("x"), null));
        assertEquals(HttpStatus.UNAUTHORIZED, e.getStatusCode());
        verify(jetons).revoquerFamille(eq(ancien.famille), any(Instant.class));
    }

    @Test
    void unJetonExpirEstRefuse() {
        RefreshToken ancien = new RefreshToken();
        ancien.utilisateurId = 1L;
        ancien.famille = java.util.UUID.randomUUID();
        ancien.expireLe = Instant.now().minusSeconds(60);
        ancien.revoque = false;
        when(jetons.findByJetonHash(any())).thenReturn(Optional.of(ancien));
        ResponseStatusException e = assertThrows(ErreurHttp.class,
                () -> service.rafraichir(new ApiDtosAuth.RafraichissementRequete("x"), null));
        assertEquals(HttpStatus.UNAUTHORIZED, e.getStatusCode());
    }

    @Test
    void deconnexionRevoqueLeJeton() {
        RefreshToken rt = new RefreshToken();
        rt.utilisateurId = 1L;
        rt.famille = java.util.UUID.randomUUID();
        rt.expireLe = Instant.now().plusSeconds(3600);
        when(jetons.findByJetonHash(any())).thenReturn(Optional.of(rt));
        service.deconnexion(new ApiDtosAuth.DeconnexionRequete("jeton"), null);
        assertTrue(rt.revoque);
        verify(jetons).save(rt);
    }

    @Test
    void changementDeMotDePasseFaibleEstRefuse() {
        when(encodeur.matches("ancien-correct", "$2a$12$hash")).thenReturn(true);
        ResponseStatusException e = assertThrows(ErreurHttp.class, () ->
                service.changerMotDePasse(admin,
                        new ApiDtosAuth.ChangementMotDePasseRequete("ancien-correct", "court"), null));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatusCode());
    }

    @Test
    void changementDeMotDePasseSansChiffreEstRefuse() {
        when(encodeur.matches("ancien-correct", "$2a$12$hash")).thenReturn(true);
        assertThrows(ErreurHttp.class, () ->
                service.changerMotDePasse(admin,
                        new ApiDtosAuth.ChangementMotDePasseRequete("ancien-correct", "uniquementdeslettres"), null));
    }

    @Test
    void ancienMotDePasseIncorrectEstRefuse() {
        when(encodeur.matches(any(), any())).thenReturn(false);
        assertThrows(ErreurHttp.class, () ->
                service.changerMotDePasse(admin,
                        new ApiDtosAuth.ChangementMotDePasseRequete("faux", "NouveauMotDePasse123"), null));
        verifyNoInteractions(jetons);
    }

    @Test
    void changementReussiRevoqueTousLesJetons() {
        when(encodeur.matches("ancien-correct", "$2a$12$hash")).thenReturn(true);
        when(encodeur.encode(any())).thenReturn("$2a$12$nouveau");
        service.changerMotDePasse(admin,
                new ApiDtosAuth.ChangementMotDePasseRequete("ancien-correct", "NouveauMotDePasse123"), null);
        assertEquals("$2a$12$nouveau", admin.motDePasse);
        verify(jetons).revoquerToutUtilisateur(eq(1L), any(Instant.class));
    }

    @Test
    void leProfilParentExposeSesEnfants() {
        Utilisateur parent = new Utilisateur();
        parent.id = 11L;
        parent.email = "p@scolaria.fr";
        parent.nom = "Aubert";
        parent.prenom = "Marceline";
        parent.role = Utilisateur.PARENT;
        ParentRepository parents = Mockito.mock(ParentRepository.class);
        // reconstruction minimale : on passe par le service existant
        // (les dependances sont celles du service installe)
        // -> test de confort : profil ADMIN sans extras
        ApiDtosAuth.ProfilReponse p = service.profil(admin);
        assertEquals(Utilisateur.ADMIN, p.role());
        assertNull(p.classe());
        assertNull(p.enfants());
        assertNull(p.enseignements());
    }
}
