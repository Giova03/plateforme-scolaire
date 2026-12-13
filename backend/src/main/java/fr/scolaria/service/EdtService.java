package fr.scolaria.service;

import fr.scolaria.api.ApiDtos;
import fr.scolaria.depot.ClasseRepository;
import fr.scolaria.depot.CreneauEdtRepository;
import fr.scolaria.depot.EleveRepository;
import fr.scolaria.depot.EnseignementRepository;
import fr.scolaria.depot.MatiereRepository;
import fr.scolaria.depot.ProfesseurRepository;
import fr.scolaria.depot.UtilisateurRepository;
import fr.scolaria.entite.Classe;
import fr.scolaria.entite.CreneauEdt;
import fr.scolaria.entite.Matiere;
import fr.scolaria.entite.Professeur;
import fr.scolaria.entite.Utilisateur;
import fr.scolaria.erreur.ErreurHttp;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Comparator;
import java.util.List;

/** Emploi du temps avec portee selon le role (eleve, parent, professeur, admin). */
@Service
public class EdtService {

    private final CreneauEdtRepository creneaux;
    private final MatiereRepository matieres;
    private final ProfesseurRepository professeurs;
    private final UtilisateurRepository utilisateurs;
    private final ClasseRepository classes;
    private final EleveRepository eleves;
    private final EnseignementRepository enseignements;
    private final PerimetreAccesService perimetre;

    public EdtService(CreneauEdtRepository creneaux, MatiereRepository matieres, ProfesseurRepository professeurs,
                      UtilisateurRepository utilisateurs, ClasseRepository classes, EleveRepository eleves,
                      EnseignementRepository enseignements, PerimetreAccesService perimetre) {
        this.creneaux = creneaux;
        this.matieres = matieres;
        this.professeurs = professeurs;
        this.utilisateurs = utilisateurs;
        this.classes = classes;
        this.eleves = eleves;
        this.enseignements = enseignements;
        this.perimetre = perimetre;
    }

    @Transactional(readOnly = true)
    public List<ApiDtos.CreneauVue> creneaux(Utilisateur courant, Long classeIdParam) {
        List<CreneauEdt> liste;
        switch (courant.role) {
            case Utilisateur.ELEVE -> {
                var moi = eleves.findByUtilisateurId(courant.id)
                        .orElseThrow(() -> new ErreurHttp(HttpStatus.NOT_FOUND, PerimetreAccesService.INTROUVABLE));
                liste = creneaux.findByClasseIdOrderByJourAscHeureDebutAsc(moi.classeId);
            }
            case Utilisateur.PARENT -> {
                var parent = perimetre.parentDe(courant.id);
                List<Long> classesParent = parent == null ? List.of() : perimetre.classeIdsDuParent(parent.id);
                if (classesParent.isEmpty()) {
                    throw new ErreurHttp(HttpStatus.NOT_FOUND, PerimetreAccesService.INTROUVABLE);
                }
                liste = creneaux.findByClasseIdInOrderByJourAscHeureDebutAsc(classesParent);
            }
            case Utilisateur.PROFESSEUR -> {
                Professeur prof = perimetre.professeurDe(courant.id);
                if (prof == null) {
                    throw new ErreurHttp(HttpStatus.NOT_FOUND, PerimetreAccesService.INTROUVABLE);
                }
                liste = creneaux.findByProfesseurIdOrderByJourAscHeureDebutAsc(prof.id);
            }
            default -> {
                if (classeIdParam == null) {
                    throw new ErreurHttp(HttpStatus.BAD_REQUEST, "Parametre classeId requis.");
                }
                Classe classe = classes.findById(classeIdParam)
                        .orElseThrow(() -> new ErreurHttp(HttpStatus.NOT_FOUND, PerimetreAccesService.INTROUVABLE));
                liste = creneaux.findByClasseIdOrderByJourAscHeureDebutAsc(classe.id);
            }
        }
        List<ApiDtos.CreneauVue> vues = liste.stream().map(this::vue).toList();
        vues = vues.stream().sorted(Comparator.comparingInt(ApiDtos.CreneauVue::jour)
                .thenComparing(ApiDtos.CreneauVue::heureDebut)).toList();
        return vues;
    }

    private ApiDtos.CreneauVue vue(CreneauEdt c) {
        Matiere matiere = matieres.findById(c.matiereId).orElse(null);
        ApiDtos.PersonneResume prof = professeurs.findById(c.professeurId)
                .flatMap(p -> utilisateurs.findById(p.utilisateurId))
                .map(u -> new ApiDtos.PersonneResume(u.id, u.nom, u.prenom))
                .orElse(null);
        Classe classe = classes.findById(c.classeId).orElse(null);
        return new ApiDtos.CreneauVue(c.id, c.jour, c.heureDebut.toString(), c.heureFin.toString(),
                matiere == null ? null : new ApiDtos.MatiereResume(matiere.id, matiere.libelle),
                prof, c.salle,
                classe == null ? null : new ApiDtos.ClasseResume(classe.id, classe.libelle));
    }
}
