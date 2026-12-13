package fr.scolaria.service;

import fr.scolaria.depot.EleveRepository;
import fr.scolaria.depot.EnseignementRepository;
import fr.scolaria.depot.ParentRepository;
import fr.scolaria.depot.ProfesseurRepository;
import fr.scolaria.depot.UtilisateurRepository;
import fr.scolaria.entite.Eleve;
import fr.scolaria.entite.Enseignement;
import fr.scolaria.entite.Parent;
import fr.scolaria.entite.Professeur;
import fr.scolaria.entite.Utilisateur;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.List;
import org.springframework.web.server.ResponseStatusException;

/** Verification centralisee du perimetre d'acces (anti-IDOR) : tout echec renvoie 404, comme une ressource inexistante. */
@Service
public class PerimetreAccesService {

    public static final String INTROUVABLE = "Ressource introuvable.";

    private final UtilisateurRepository utilisateurs;
    private final ProfesseurRepository professeurs;
    private final ParentRepository parents;
    private final EleveRepository eleves;
    private final EnseignementRepository enseignements;

    public PerimetreAccesService(UtilisateurRepository utilisateurs, ProfesseurRepository professeurs,
                                 ParentRepository parents, EleveRepository eleves,
                                 EnseignementRepository enseignements) {
        this.utilisateurs = utilisateurs;
        this.professeurs = professeurs;
        this.parents = parents;
        this.eleves = eleves;
        this.enseignements = enseignements;
    }

    public Utilisateur courant() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, INTROUVABLE);
        }
        return utilisateurs.findById(Long.parseLong(auth.getName()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, INTROUVABLE));
    }

    public boolean estAdmin(Utilisateur u) {
        return Utilisateur.ADMIN.equals(u.role);
    }

    public Professeur professeurDe(Long utilisateurId) {
        return professeurs.findByUtilisateurId(utilisateurId).orElse(null);
    }

    public Parent parentDe(Long utilisateurId) {
        return parents.findByUtilisateurId(utilisateurId).orElse(null);
    }

    public List<Long> classeIdsDuProfesseur(Long professeurId) {
        return enseignements.findByProfesseurId(professeurId).stream().map(e -> e.classeId).distinct().toList();
    }

    public List<Eleve> enfantsDuParent(Long parentId) {
        return eleves.enfantsDeParent(parentId);
    }

    public List<Long> classeIdsDuParent(Long parentId) {
        return enfantsDuParent(parentId).stream().map(e -> e.classeId).distinct().toList();
    }

    /** Classes visibles selon le role (null = toutes, pour ADMIN). */
    public List<Long> classesAccessibles(Utilisateur u) {
        if (estAdmin(u)) {
            return null;
        }
        switch (u.role) {
            case Utilisateur.PROFESSEUR -> {
                Professeur prof = professeurDe(u.id);
                return prof == null ? List.of() : classeIdsDuProfesseur(prof.id);
            }
            case Utilisateur.PARENT -> {
                Parent parent = parentDe(u.id);
                return parent == null ? List.of() : classeIdsDuParent(parent.id);
            }
            case Utilisateur.ELEVE -> {
                Eleve moi = eleves.findByUtilisateurId(u.id).orElse(null);
                return moi == null ? List.of() : List.of(moi.classeId);
            }
            default -> {
                return List.of();
            }
        }
    }

    /** Eleves du perimetre de l'utilisateur courant (ADMIN : tous). */
    public List<Eleve> elevesAccessibles(Utilisateur u) {
        if (estAdmin(u)) {
            return eleves.findAll();
        }
        List<Eleve> resultat = new ArrayList<>();
        switch (u.role) {
            case Utilisateur.PROFESSEUR -> {
                Professeur prof = professeurDe(u.id);
                if (prof != null) {
                    resultat.addAll(eleves.findByClasseIdIn(classeIdsDuProfesseur(prof.id)));
                }
            }
            case Utilisateur.PARENT -> {
                Parent parent = parentDe(u.id);
                if (parent != null) {
                    resultat.addAll(enfantsDuParent(parent.id));
                }
            }
            case Utilisateur.ELEVE -> eleves.findByUtilisateurId(u.id).ifPresent(resultat::add);
            default -> { }
        }
        return resultat;
    }

    public Eleve eleveOu404(Long eleveId) {
        return eleves.findById(eleveId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, INTROUVABLE));
    }

    /** L'eleve doit appartenir au perimetre de l'utilisateur courant, sinon 404. */
    public void exigerEleveVisible(Utilisateur u, Eleve eleve) {
        if (estAdmin(u)) {
            return;
        }
        boolean visible = switch (u.role) {
            case Utilisateur.ELEVE -> eleve.utilisateurId != null && eleve.utilisateurId.equals(u.id);
            case Utilisateur.PARENT -> parentDe(u.id) != null && enfantsDuParent(parentDe(u.id).id)
                    .stream().anyMatch(e -> e.id.equals(eleve.id));
            case Utilisateur.PROFESSEUR -> professeurDe(u.id) != null
                    && enseignements.existsByProfesseurIdAndClasseId(professeurDe(u.id).id, eleve.classeId);
            default -> false;
        };
        if (!visible) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, INTROUVABLE);
        }
    }

    public Enseignement enseignementOu404(Long enseignementId) {
        return enseignements.findById(enseignementId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, INTROUVABLE));
    }

    /** L'enseignement doit appartenir au professeur courant (ou etre ADMIN). */
    public void exigerEnseignementDuProfesseur(Utilisateur u, Enseignement enseignement) {
        if (estAdmin(u)) {
            return;
        }
        Professeur prof = professeurDe(u.id);
        if (prof == null || !enseignement.professeurId.equals(prof.id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, INTROUVABLE);
        }
    }

    public boolean professeurEnseigneClasse(Utilisateur u, Long classeId) {
        Professeur prof = professeurDe(u.id);
        return prof != null && enseignements.existsByProfesseurIdAndClasseId(prof.id, classeId);
    }
}
