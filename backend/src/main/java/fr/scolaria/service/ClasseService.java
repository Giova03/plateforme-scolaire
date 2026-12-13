package fr.scolaria.service;

import fr.scolaria.api.ApiDtos;
import fr.scolaria.depot.ClasseRepository;
import fr.scolaria.depot.EleveRepository;
import fr.scolaria.depot.ProfesseurRepository;
import fr.scolaria.depot.UtilisateurRepository;
import fr.scolaria.entite.Classe;
import fr.scolaria.entite.Professeur;
import fr.scolaria.entite.Utilisateur;
import fr.scolaria.erreur.ErreurHttp;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

/** Gestion des classes et du referentiel (matieres, periodes). */
@Service
public class ClasseService {

    private final ClasseRepository classes;
    private final EleveRepository eleves;
    private final ProfesseurRepository professeurs;
    private final UtilisateurRepository utilisateurs;
    private final PerimetreAccesService perimetre;
    private final AuditLogService audit;

    public ClasseService(ClasseRepository classes, EleveRepository eleves, ProfesseurRepository professeurs,
                         UtilisateurRepository utilisateurs, PerimetreAccesService perimetre, AuditLogService audit) {
        this.classes = classes;
        this.eleves = eleves;
        this.professeurs = professeurs;
        this.utilisateurs = utilisateurs;
        this.perimetre = perimetre;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<ApiDtos.ClasseVue> liste() {
        return classes.findAllByOrderByLibelleAsc().stream().map(this::vue).toList();
    }

    @Transactional
    public ApiDtos.ClasseVue creer(ApiDtos.ClasseRequete requete, Utilisateur admin, HttpServletRequest http) {
        classes.findByLibelle(requete.libelle()).ifPresent(c -> {
            throw new ErreurHttp(HttpStatus.CONFLICT, "Une classe avec ce libelle existe deja.");
        });
        Classe c = new Classe();
        c.libelle = requete.libelle().trim();
        c.niveau = requete.niveau().trim();
        c.anneeScolaire = requete.anneeScolaire().trim();
        if (requete.professeurPrincipalId() != null) {
            Professeur prof = professeurs.findById(requete.professeurPrincipalId())
                    .orElseThrow(() -> new ErreurHttp(HttpStatus.NOT_FOUND, PerimetreAccesService.INTROUVABLE));
            c.professeurPrincipalId = prof.id;
        }
        c = classes.save(c);
        audit.journaliser(admin.id, "classe_creee", c.libelle, "annee " + c.anneeScolaire, http);
        return vue(c);
    }

    @Transactional(readOnly = true)
    public ApiDtos.ClasseDetailVue detail(Long id, Utilisateur courant) {
        Classe c = trouveOu404(id);
        // Scoping : PROF si il enseigne la classe, PARENT si un enfant y est, ELEVE si c'est sa classe
        switch (courant.role) {
            case Utilisateur.PROFESSEUR -> {
                if (!perimetre.professeurEnseigneClasse(courant, c.id)) {
                    throw new ErreurHttp(HttpStatus.NOT_FOUND, PerimetreAccesService.INTROUVABLE);
                }
            }
            case Utilisateur.PARENT -> {
                if (!perimetre.classeIdsDuParent(parentIdCourant(courant)).contains(c.id)) {
                    throw new ErreurHttp(HttpStatus.NOT_FOUND, PerimetreAccesService.INTROUVABLE);
                }
            }
            case Utilisateur.ELEVE -> {
                var moi = eleves.findByUtilisateurId(courant.id);
                if (moi.isEmpty() || !moi.get().classeId.equals(c.id)) {
                    throw new ErreurHttp(HttpStatus.NOT_FOUND, PerimetreAccesService.INTROUVABLE);
                }
            }
            default -> { }
        }
        var lignes = eleves.findByClasseIdOrderByNomAscPrenomAsc(c.id).stream()
                .map(e -> new ApiDtos.EleveLigne(e.id, e.nom, e.prenom)).toList();
        return new ApiDtos.ClasseDetailVue(c.id, c.libelle, c.niveau, c.anneeScolaire, principal(c), lignes);
    }

    private Long parentIdCourant(Utilisateur courant) {
        var parent = perimetre.parentDe(courant.id);
        if (parent == null) {
            throw new ErreurHttp(HttpStatus.NOT_FOUND, PerimetreAccesService.INTROUVABLE);
        }
        return parent.id;
    }

    private ApiDtos.ClasseVue vue(Classe c) {
        return new ApiDtos.ClasseVue(c.id, c.libelle, c.niveau, c.anneeScolaire, principal(c),
                eleves.countByClasseId(c.id));
    }

    private ApiDtos.PersonneResume principal(Classe c) {
        if (c.professeurPrincipalId == null) {
            return null;
        }
        return professeurs.findById(c.professeurPrincipalId)
                .flatMap(p -> utilisateurs.findById(p.utilisateurId))
                .map(u -> new ApiDtos.PersonneResume(u.id, u.nom, u.prenom))
                .orElse(null);
    }

    private Classe trouveOu404(Long id) {
        return classes.findById(id)
                .orElseThrow(() -> new ErreurHttp(HttpStatus.NOT_FOUND, PerimetreAccesService.INTROUVABLE));
    }
}
