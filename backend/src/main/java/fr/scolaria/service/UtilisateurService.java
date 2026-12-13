package fr.scolaria.service;

import fr.scolaria.api.ApiDtos;
import fr.scolaria.depot.ProfesseurRepository;
import fr.scolaria.depot.UtilisateurRepository;
import fr.scolaria.entite.Utilisateur;
import fr.scolaria.erreur.ErreurHttp;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

/** Gestion des comptes utilisateurs (ADMIN). */
@Service
public class UtilisateurService {

    private final UtilisateurRepository utilisateurs;
    private final ProfesseurRepository professeurs;
    private final PasswordEncoder encodeur;
    private final AuditLogService audit;

    public UtilisateurService(UtilisateurRepository utilisateurs, ProfesseurRepository professeurs,
                              PasswordEncoder encodeur, AuditLogService audit) {
        this.utilisateurs = utilisateurs;
        this.professeurs = professeurs;
        this.encodeur = encodeur;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public ApiDtos.PageReponse<ApiDtos.UtilisateurVue> liste(String q, String role, int page, int taille) {
        String qNet = q == null ? "" : q.trim();
        String roleNet = role == null || role.isBlank() ? null : role.trim();
        Page<Utilisateur> resultat = utilisateurs.rechercher(qNet, roleNet, PageRequest.of(page, taille));
        return new ApiDtos.PageReponse<>(resultat.getContent().stream().map(UtilisateurService::vue).toList(),
                resultat.getNumber(), resultat.getSize(), resultat.getTotalElements(),
                resultat.getTotalPages());
    }

    @Transactional(readOnly = true)
    public ApiDtos.UtilisateurVue detail(Long id) {
        return vue(trouveOu404(id));
    }

    @Transactional
    public ApiDtos.UtilisateurVue creer(ApiDtos.UtilisateurAdminRequete requete, Utilisateur admin,
                                        HttpServletRequest http) {
        if (!List.of(Utilisateur.ADMIN, Utilisateur.PROFESSEUR, Utilisateur.PARENT, Utilisateur.ELEVE)
                .contains(requete.role())) {
            throw new ErreurHttp(HttpStatus.BAD_REQUEST, "Role invalide.");
        }
        validerMotDePasse(requete.motDePasse());
        if (utilisateurs.countByEmailIgnoreCase(requete.email().trim()) > 0) {
            throw new ErreurHttp(HttpStatus.CONFLICT, "Email deja utilise.");
        }
        Utilisateur u = new Utilisateur();
        u.email = requete.email().trim();
        u.motDePasse = encodeur.encode(requete.motDePasse());
        u.nom = requete.nom().trim();
        u.prenom = requete.prenom().trim();
        u.role = requete.role();
        u.actif = true;
        u = utilisateurs.save(u);
        if (Utilisateur.PROFESSEUR.equals(u.role)) {
            var prof = new fr.scolaria.entite.Professeur();
            prof.utilisateurId = u.id;
            professeurs.save(prof);
        }
        audit.journaliser(admin.id, "utilisateur_cree", u.email, "role " + u.role, http);
        return vue(u);
    }

    @Transactional
    public ApiDtos.UtilisateurVue modifier(Long id, ApiDtos.UtilisateurModifRequete requete, Utilisateur admin,
                                           HttpServletRequest http) {
        Utilisateur u = trouveOu404(id);
        if (utilisateurs.countByEmailIgnoreCase(requete.email().trim()) > 0
                && !u.email.equalsIgnoreCase(requete.email().trim())) {
            throw new ErreurHttp(HttpStatus.CONFLICT, "Email deja utilise.");
        }
        u.email = requete.email().trim();
        u.nom = requete.nom().trim();
        u.prenom = requete.prenom().trim();
        u.role = requete.role();
        u.actif = requete.actif();
        u = utilisateurs.save(u);
        audit.journaliser(admin.id, "utilisateur_modifie", u.email, "role " + u.role, http);
        return vue(u);
    }

    @Transactional
    public void supprimer(Long id, Utilisateur admin, HttpServletRequest http) {
        if (id.equals(admin.id)) {
            throw new ErreurHttp(HttpStatus.BAD_REQUEST, "Impossible de supprimer votre propre compte.");
        }
        Utilisateur u = trouveOu404(id);
        utilisateurs.delete(u);
        audit.journaliser(admin.id, "utilisateur_supprime", u.email, null, http);
    }

    private Utilisateur trouveOu404(Long id) {
        return utilisateurs.findById(id)
                .orElseThrow(() -> new ErreurHttp(HttpStatus.NOT_FOUND, PerimetreAccesService.INTROUVABLE));
    }

    private static void validerMotDePasse(String motDePasse) {
        if (motDePasse.length() < 10 || !motDePasse.matches(".*[A-Za-z].*") || !motDePasse.matches(".*[0-9].*")) {
            throw new ErreurHttp(HttpStatus.BAD_REQUEST,
                    "Le mot de passe doit contenir au moins 10 caracteres, dont une lettre et un chiffre.");
        }
    }

    private static ApiDtos.UtilisateurVue vue(Utilisateur u) {
        return new ApiDtos.UtilisateurVue(u.id, u.email, u.nom, u.prenom, u.role, u.actif, u.creeLe, u.dernierAcces);
    }
}
