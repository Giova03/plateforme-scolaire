package fr.scolaria.service;

import fr.scolaria.api.ApiDtosV3;
import fr.scolaria.depot.ClasseRepository;
import fr.scolaria.depot.EleveRepository;
import fr.scolaria.depot.NoteRepository;
import fr.scolaria.depot.PaiementRepository;
import fr.scolaria.depot.UtilisateurRepository;
import fr.scolaria.entite.Classe;
import fr.scolaria.entite.Eleve;
import fr.scolaria.entite.Note;
import fr.scolaria.entite.Utilisateur;
import fr.scolaria.erreur.ErreurHttp;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Recherche globale (CTRL+K) : resultats scelles au perimetre de l'utilisateur courant.
 * ADMIN : eleves, classes, professeurs, parents, notes, paiements. PROFESSEUR : eleves et classes
 * de ses enseignements. PARENT : ses enfants et leurs classes. ELEVE : lui-meme et sa classe.
 */
@Service
public class RechercheService {

    private static final int MAX_PAR_CATEGORIE = 6;

    private final EleveRepository eleves;
    private final ClasseRepository classes;
    private final UtilisateurRepository utilisateurs;
    private final NoteRepository notes;
    private final PaiementRepository paiements;
    private final PerimetreAccesService perimetre;

    public RechercheService(EleveRepository eleves, ClasseRepository classes, UtilisateurRepository utilisateurs,
                            NoteRepository notes, PaiementRepository paiements, PerimetreAccesService perimetre) {
        this.eleves = eleves;
        this.classes = classes;
        this.utilisateurs = utilisateurs;
        this.notes = notes;
        this.paiements = paiements;
        this.perimetre = perimetre;
    }

    @Transactional(readOnly = true)
    public List<ApiDtosV3.ResultatRecherche> rechercher(Utilisateur courant, String requete) {
        String q = requete == null ? "" : requete.trim();
        if (q.length() < 2) {
            throw new ErreurHttp(HttpStatus.BAD_REQUEST, "Saisissez au moins 2 caracteres pour rechercher.");
        }
        if (q.length() > 60) {
            q = q.substring(0, 60);
        }
        Pageable limite = PageRequest.of(0, MAX_PAR_CATEGORIE);
        List<ApiDtosV3.ResultatRecherche> resultats = new ArrayList<>();

        if (perimetre.estAdmin(courant)) {
            for (Eleve e : eleves.rechercherTous(q, limite)) {
                resultats.add(eleveResultat(e, null));
            }
            for (Classe c : classes.rechercher(q, limite)) {
                resultats.add(new ApiDtosV3.ResultatRecherche("CLASSE", c.id, c.libelle, c.niveau + " — " + c.anneeScolaire));
            }
            for (Utilisateur u : utilisateurs.rechercher(q, null, limite)) {
                String type = Utilisateur.PROFESSEUR.equals(u.role) ? "PROFESSEUR"
                        : Utilisateur.PARENT.equals(u.role) ? "PARENT" : null;
                if (type != null) {
                    resultats.add(new ApiDtosV3.ResultatRecherche(type, u.id, u.prenom + " " + u.nom, u.email));
                }
            }
            for (Note n : notes.rechercherParIntitule(q, limite)) {
                resultats.add(new ApiDtosV3.ResultatRecherche("NOTE", n.id, n.intitule,
                        "note du " + n.dateNote));
            }
            for (var p : paiements.findByReferenceContainingIgnoreCase(q, limite)) {
                resultats.add(new ApiDtosV3.ResultatRecherche("PAIEMENT", p.id,
                        p.reference == null ? "Paiement" : p.reference, p.moyen));
            }
            return resultats;
        }

        switch (courant.role) {
            case Utilisateur.PROFESSEUR -> {
                List<Long> idsClasses = perimetre.classeIdsDuProfesseur(
                        perimetre.professeurDe(courant.id) == null ? -1 : perimetre.professeurDe(courant.id).id);
                if (!idsClasses.isEmpty()) {
                    for (Eleve e : eleves.rechercherDansClasses(idsClasses, q, limite)) {
                        resultats.add(eleveResultat(e, null));
                    }
                    for (Classe c : classes.rechercher(q, limite)) {
                        if (idsClasses.contains(c.id)) {
                            resultats.add(new ApiDtosV3.ResultatRecherche("CLASSE", c.id, c.libelle,
                                    c.niveau + " — " + c.anneeScolaire));
                        }
                    }
                }
            }
            case Utilisateur.PARENT -> {
                var parent = perimetre.parentDe(courant.id);
                if (parent != null) {
                    for (Eleve e : perimetre.enfantsDuParent(parent.id)) {
                        if (contient(e, q)) {
                            resultats.add(eleveResultat(e, null));
                        }
                    }
                }
            }
            case Utilisateur.ELEVE -> {
                Eleve moi = eleves.findByUtilisateurId(courant.id).orElse(null);
                if (moi != null && contient(moi, q)) {
                    resultats.add(eleveResultat(moi, null));
                }
            }
            default -> { }
        }
        return resultats;
    }

    private boolean contient(Eleve e, String q) {
        String texte = (e.prenom + " " + e.nom + " " + e.nom + " " + e.prenom).toLowerCase();
        return texte.contains(q.toLowerCase());
    }

    private ApiDtosV3.ResultatRecherche eleveResultat(Eleve e, String sousTitre) {
        Classe c = classes.findById(e.classeId).orElse(null);
        String detail = sousTitre != null ? sousTitre
                : c == null ? "Eleve" : "Eleve — " + c.libelle;
        return new ApiDtosV3.ResultatRecherche("ELEVE", e.id, e.prenom + " " + e.nom, detail);
    }
}
