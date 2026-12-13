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
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

/** Gestion des eleves avec controle de perimetre (anti-IDOR). */
@Service
public class EleveService {

    private final EleveRepository eleves;
    private final ClasseRepository classes;
    private final UtilisateurRepository utilisateurs;
    private final ProfesseurRepository professeurs;
    private final PerimetreAccesService perimetre;
    private final AuditLogService audit;
    private final PasswordEncoder encodeur;

    public EleveService(EleveRepository eleves, ClasseRepository classes, UtilisateurRepository utilisateurs,
                        ProfesseurRepository professeurs, PerimetreAccesService perimetre, AuditLogService audit,
                        PasswordEncoder encodeur) {
        this.eleves = eleves;
        this.classes = classes;
        this.utilisateurs = utilisateurs;
        this.professeurs = professeurs;
        this.perimetre = perimetre;
        this.audit = audit;
        this.encodeur = encodeur;
    }

    @Transactional(readOnly = true)
    public ApiDtos.PageReponse<ApiDtos.EleveVue> liste(Utilisateur courant, Long classeId, String q,
                                                       int page, int taille) {
        String qNet = q == null ? "" : q.trim();
        if (perimetre.estAdmin(courant)) {
            var resultat = eleves.rechercher(classeId, qNet, PageRequest.of(page, taille));
            var contenu = resultat.getContent().stream().map(this::vue).toList();
            return new ApiDtos.PageReponse<>(contenu, resultat.getNumber(), resultat.getSize(),
                    resultat.getTotalElements(), resultat.getTotalPages());
        }
        List<Eleve> filtrés = perimetre.elevesAccessibles(courant).stream()
                .filter(e -> classeId == null || e.classeId.equals(classeId))
                .filter(e -> {
                    String complet = (e.prenom + " " + e.nom).toLowerCase();
                    String inverse = (e.nom + " " + e.prenom).toLowerCase();
                    return qNet.isEmpty() || complet.contains(qNet.toLowerCase()) || inverse.contains(qNet.toLowerCase());
                })
                .sorted(java.util.Comparator.comparing((Eleve e) -> e.nom).thenComparing(e -> e.prenom))
                .toList();
        int depuis = Math.min(page * taille, filtrés.size());
        int jusquA = Math.min(depuis + taille, filtrés.size());
        var contenu = filtrés.subList(depuis, jusquA).stream().map(this::vue).toList();
        int totalPages = (int) Math.ceil((double) filtrés.size() / Math.max(1, taille));
        return new ApiDtos.PageReponse<>(contenu, page, taille, filtrés.size(), totalPages);
    }

    @Transactional(readOnly = true)
    public ApiDtos.EleveVue detail(Long id, Utilisateur courant) {
        Eleve e = perimetre.eleveOu404(id);
        perimetre.exigerEleveVisible(courant, e);
        return vue(e);
    }

    @Transactional
    public ApiDtos.EleveVue creer(ApiDtos.EleveRequete requete, Utilisateur admin, HttpServletRequest http) {
        Classe classe = classes.findById(requete.classeId())
                .orElseThrow(() -> new ErreurHttp(HttpStatus.NOT_FOUND, PerimetreAccesService.INTROUVABLE));
        Eleve e = new Eleve();
        e.prenom = requete.prenom().trim();
        e.nom = requete.nom().trim();
        e.dateNaissance = requete.dateNaissance();
        e.sexe = valideSexe(requete.sexe());
        e.classeId = classe.id;
        if (requete.emailCompte() != null && !requete.emailCompte().isBlank()) {
            if (requete.motDePasseCompte() == null || requete.motDePasseCompte().length() < 10
                    || !requete.motDePasseCompte().matches(".*[A-Za-z].*")
                    || !requete.motDePasseCompte().matches(".*[0-9].*")) {
                throw new ErreurHttp(HttpStatus.BAD_REQUEST,
                        "Le mot de passe doit contenir au moins 10 caracteres, dont une lettre et un chiffre.");
            }
            if (utilisateurs.countByEmailIgnoreCase(requete.emailCompte().trim()) > 0) {
                throw new ErreurHttp(HttpStatus.CONFLICT, "Email deja utilise.");
            }
            Utilisateur compte = new Utilisateur();
            compte.email = requete.emailCompte().trim();
            compte.motDePasse = encodeur.encode(requete.motDePasseCompte());
            compte.nom = e.nom;
            compte.prenom = e.prenom;
            compte.role = Utilisateur.ELEVE;
            compte.actif = true;
            compte = utilisateurs.save(compte);
            e.utilisateurId = compte.id;
        }
        e = eleves.save(e);
        audit.journaliser(admin.id, "eleve_cree", e.nom + " " + e.prenom, "classe " + classe.libelle, http);
        return vue(e);
    }

    @Transactional
    public ApiDtos.EleveVue modifier(Long id, ApiDtos.EleveModifRequete requete, Utilisateur admin,
                                     HttpServletRequest http) {
        Eleve e = eleves.findById(id)
                .orElseThrow(() -> new ErreurHttp(HttpStatus.NOT_FOUND, PerimetreAccesService.INTROUVABLE));
        Classe classe = classes.findById(requete.classeId())
                .orElseThrow(() -> new ErreurHttp(HttpStatus.NOT_FOUND, PerimetreAccesService.INTROUVABLE));
        e.prenom = requete.prenom().trim();
        e.nom = requete.nom().trim();
        e.dateNaissance = requete.dateNaissance();
        e.sexe = valideSexe(requete.sexe());
        e.classeId = classe.id;
        e = eleves.save(e);
        audit.journaliser(admin.id, "eleve_modifie", e.nom + " " + e.prenom, "classe " + classe.libelle, http);
        return vue(e);
    }

    @Transactional
    public void supprimer(Long id, Utilisateur admin, HttpServletRequest http) {
        Eleve e = eleves.findById(id)
                .orElseThrow(() -> new ErreurHttp(HttpStatus.NOT_FOUND, PerimetreAccesService.INTROUVABLE));
        eleves.delete(e);
        audit.journaliser(admin.id, "eleve_supprime", e.nom + " " + e.prenom, null, http);
    }

    private static String valideSexe(String sexe) {
        if (sexe == null || sexe.isBlank()) {
            return null;
        }
        String s = sexe.trim().toUpperCase();
        if (!"F".equals(s) && !"M".equals(s)) {
            throw new ErreurHttp(HttpStatus.BAD_REQUEST, "Le sexe doit etre F ou M.");
        }
        return s;
    }

    private ApiDtos.EleveVue vue(Eleve e) {
        Classe c = classes.findById(e.classeId).orElse(null);
        return new ApiDtos.EleveVue(e.id, e.prenom, e.nom, e.dateNaissance, e.sexe,
                c == null ? null : new ApiDtos.ClasseResume(c.id, c.libelle));
    }
}
