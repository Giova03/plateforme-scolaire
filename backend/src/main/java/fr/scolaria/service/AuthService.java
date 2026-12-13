package fr.scolaria.service;

import fr.scolaria.api.ApiDtos;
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
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

/** Authentification : connexion, rotation des jetons de rafraichissement, deconnexion, mot de passe, profil. */
@Service
public class AuthService {

    public static final Duration TTL_REFRESH = Duration.ofDays(30);

    private final UtilisateurRepository utilisateurs;
    private final RefreshTokenRepository jetons;
    private final ProfesseurRepository professeurs;
    private final ParentRepository parents;
    private final EleveRepository eleves;
    private final EnseignementRepository enseignements;
    private final ClasseRepository classes;
    private final MatiereRepository matieres;
    private final PasswordEncoder encodeur;
    private final JwtService jwt;
    private final RateLimiterService limiteur;
    private final AuditLogService audit;
    private final org.springframework.transaction.support.TransactionTemplate revocationIsolee;
    /** Hash factice (BCrypt 12) pour egaliser le temps de reponse quand l email est inconnu (anti-enumeration). */
    private final String hashFantome;

    public AuthService(UtilisateurRepository utilisateurs, RefreshTokenRepository jetons,
                       ProfesseurRepository professeurs, ParentRepository parents, EleveRepository eleves,
                       EnseignementRepository enseignements, ClasseRepository classes, MatiereRepository matieres,
                       PasswordEncoder encodeur, JwtService jwt, RateLimiterService limiteur, AuditLogService audit,
                       org.springframework.transaction.support.TransactionTemplate revocationIsolee) {
        this.utilisateurs = utilisateurs;
        this.jetons = jetons;
        this.professeurs = professeurs;
        this.parents = parents;
        this.eleves = eleves;
        this.enseignements = enseignements;
        this.classes = classes;
        this.matieres = matieres;
        this.encodeur = encodeur;
        this.jwt = jwt;
        this.limiteur = limiteur;
        this.audit = audit;
        this.revocationIsolee = revocationIsolee;
        this.hashFantome = encodeur.encode("inconnu");
    }

    @Transactional
    public ApiDtosAuth.SessionReponse connexion(ApiDtosAuth.ConnexionRequete requete, HttpServletRequest http) {
        String cle = requete.email().toLowerCase().trim() + "|" + AuditLogService.ipClient(http);
        if (limiteur.bloque(cle)) {
            audit.journaliser(null, "connexion_bloquee", requete.email(), null, http);
            throw new ErreurHttp(HttpStatus.TOO_MANY_REQUESTS,
                    "Trop de tentatives de connexion. Réessayez plus tard.", limiteur.secondesRestantes(cle));
        }
        Utilisateur u = utilisateurs.findByEmailIgnoreCase(requete.email().trim()).orElse(null);
        if (u == null) {
            // Anti-enumeration : le meme travail BCrypt est effectue pour un email inconnu.
            encodeur.matches(requete.motDePasse(), hashFantome);
        }
        if (u == null || !encodeur.matches(requete.motDePasse(), u.motDePasse) || !u.actif) {
            limiteur.echec(cle);
            audit.journaliser(u == null ? null : u.id, "connexion_echec", requete.email(), null, http);
            throw new ErreurHttp(HttpStatus.UNAUTHORIZED, "Identifiants invalides.");
        }
        limiteur.succes(cle);
        u.dernierAcces = Instant.now();
        utilisateurs.save(u);
        String jeton = demarrerFamille(u);
        audit.journaliser(u.id, "connexion_succes", u.email, null, http);
        return new ApiDtosAuth.SessionReponse(jwt.emettre(u.id, u.role), jeton, jwt.expirationSecondes(), resume(u));
    }

    @Transactional
    public ApiDtosAuth.SessionReponse rafraichir(ApiDtosAuth.RafraichissementRequete requete, HttpServletRequest http) {
        RefreshToken rt = jetons.findByJetonHash(sha256(requete.refreshToken()))
                .orElseThrow(() -> invalide());
        if (rt.revoque) {
            // Reutilisation d'un jeton deja consomme : revocation de toute la famille (detection de vol),
            // dans une transaction independante pour survivre a l'exception metier.
            revocationIsolee.executeWithoutResult(s -> jetons.revoquerFamille(rt.famille, Instant.now()));
            audit.journaliser(rt.utilisateurId, "rafraichissement_reutilise", null,
                    "famille " + rt.famille + " revoquee", http);
            throw invalide();
        }
        if (rt.expireLe.isBefore(Instant.now())) {
            throw invalide();
        }
        Utilisateur u = utilisateurs.findById(rt.utilisateurId).filter(x -> x.actif)
                .orElseThrow(() -> invalide());
        rt.revoque = true;
        rt.revoqueLe = Instant.now();
        jetons.save(rt);
        String nouveau = demarrerFamille(u, rt.famille);
        audit.journaliser(u.id, "rafraichissement", u.email, null, http);
        return new ApiDtosAuth.SessionReponse(jwt.emettre(u.id, u.role), nouveau, jwt.expirationSecondes(), resume(u));
    }

    @Transactional
    public void deconnexion(ApiDtosAuth.DeconnexionRequete requete, HttpServletRequest http) {
        jetons.findByJetonHash(sha256(requete.refreshToken())).ifPresent(rt -> {
            rt.revoque = true;
            rt.revoqueLe = Instant.now();
            jetons.save(rt);
            audit.journaliser(rt.utilisateurId, "deconnexion", null, null, http);
        });
    }

    @Transactional
    public void changerMotDePasse(Utilisateur courant, ApiDtosAuth.ChangementMotDePasseRequete requete,
                                  HttpServletRequest http) {
        if (!encodeur.matches(requete.ancienMotDePasse(), courant.motDePasse)) {
            throw new ErreurHttp(HttpStatus.BAD_REQUEST, "Mot de passe actuel incorrect.");
        }
        String nouveau = requete.nouveauMotDePasse();
        if (nouveau.length() < 10 || !nouveau.matches(".*[A-Za-z].*") || !nouveau.matches(".*[0-9].*")) {
            throw new ErreurHttp(HttpStatus.BAD_REQUEST,
                    "Le nouveau mot de passe doit contenir au moins 10 caracteres, dont une lettre et un chiffre.");
        }
        courant.motDePasse = encodeur.encode(nouveau);
        utilisateurs.save(courant);
        jetons.revoquerToutUtilisateur(courant.id, Instant.now());
        audit.journaliser(courant.id, "mot_de_passe_modifie", courant.email, null, http);
    }

    @Transactional(readOnly = true)
    public ApiDtosAuth.ProfilReponse profil(Utilisateur courant) {
        List<ApiDtos.EnfantResume> enfants = null;
        List<ApiDtos.EnseignementResume> enseignementsListe = null;
        ApiDtos.ClasseResume classe = null;
        switch (courant.role) {
            case Utilisateur.ELEVE -> {
                classe = eleves.findByUtilisateurId(courant.id)
                        .flatMap(e -> classes.findById(e.classeId))
                        .map(c -> new ApiDtos.ClasseResume(c.id, c.libelle))
                        .orElse(null);
            }
            case Utilisateur.PARENT -> {
                var parent = parents.findByUtilisateurId(courant.id);
                if (parent.isPresent()) {
                    enfants = eleves.enfantsDeParent(parent.get().id).stream().map(e -> new ApiDtos.EnfantResume(
                            e.id, e.nom, e.prenom,
                            classes.findById(e.classeId).map(c -> c.libelle).orElse(null))).toList();
                } else {
                    enfants = List.of();
                }
            }
            case Utilisateur.PROFESSEUR -> {
                var prof = professeurs.findByUtilisateurId(courant.id);
                if (prof.isPresent()) {
                    enseignementsListe = enseignements.findByProfesseurId(prof.get().id).stream()
                            .map(ens -> new ApiDtos.EnseignementResume(ens.id,
                                    new ApiDtos.MatiereResume(ens.matiereId,
                                            matieres.findById(ens.matiereId).map(m -> m.libelle).orElse(null)),
                                    new ApiDtos.ClasseResume(ens.classeId,
                                            classes.findById(ens.classeId).map(c -> c.libelle).orElse(null)),
                                    eleves.countByClasseId(ens.classeId)))
                            .toList();
                } else {
                    enseignementsListe = List.of();
                }
            }
            default -> { }
        }
        return new ApiDtosAuth.ProfilReponse(courant.id, courant.email, courant.nom, courant.prenom, courant.role,
                courant.dernierAcces, classe, enfants, enseignementsListe);
    }

    // ---------- Internes ----------

    private String demarrerFamille(Utilisateur u) {
        return demarrerFamille(u, null);
    }

    private String demarrerFamille(Utilisateur u, UUID familleExistante) {
        String jeton = genererJeton();
        RefreshToken rt = new RefreshToken();
        rt.utilisateurId = u.id;
        rt.jetonHash = sha256(jeton);
        rt.famille = familleExistante != null ? familleExistante : UUID.randomUUID();
        rt.expireLe = Instant.now().plus(TTL_REFRESH);
        jetons.save(rt);
        return jeton;
    }

    private static String genererJeton() {
        byte[] octets = new byte[32];
        new SecureRandom().nextBytes(octets);
        return HexFormat.of().formatHex(octets);
    }

    private static String sha256(String valeur) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(valeur.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 indisponible");
        }
    }

    private static ErreurHttp invalide() {
        return new ErreurHttp(HttpStatus.UNAUTHORIZED, "Jeton de rafraichissement invalide.");
    }

    public static ApiDtosAuth.UtilisateurResume resume(Utilisateur u) {
        return new ApiDtosAuth.UtilisateurResume(u.id, u.email, u.nom, u.prenom, u.role);
    }
}
