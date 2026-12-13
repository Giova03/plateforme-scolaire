package fr.scolaria.service;

import fr.scolaria.api.ApiDtos;
import fr.scolaria.depot.NoteRepository;
import fr.scolaria.depot.ProfesseurRepository;
import fr.scolaria.depot.UtilisateurRepository;
import fr.scolaria.entite.Enseignement;
import fr.scolaria.entite.Note;
import fr.scolaria.entite.Periode;
import fr.scolaria.entite.Professeur;
import fr.scolaria.entite.Utilisateur;
import fr.scolaria.erreur.ErreurHttp;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Saisie et consultation des notes (0-20, pas de 0,25, coefficient 0,5-5). */
@Service
public class NoteService {

    public static final BigDecimal PAS = new BigDecimal("0.25");
    public static final BigDecimal ZERO = BigDecimal.ZERO;
    public static final BigDecimal VINGT = new BigDecimal("20");
    public static final BigDecimal COEF_MIN = new BigDecimal("0.5");
    public static final BigDecimal COEF_MAX = new BigDecimal("5");

    private final NoteRepository notes;
    private final ProfesseurRepository professeurs;
    private final UtilisateurRepository utilisateurs;
    private final PerimetreAccesService perimetre;
    private final ReferentielService referentiel;
    private final AuditLogService audit;

    public NoteService(NoteRepository notes, ProfesseurRepository professeurs, UtilisateurRepository utilisateurs,
                       PerimetreAccesService perimetre, ReferentielService referentiel, AuditLogService audit) {
        this.notes = notes;
        this.professeurs = professeurs;
        this.utilisateurs = utilisateurs;
        this.perimetre = perimetre;
        this.referentiel = referentiel;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<ApiDtos.NoteVueListe> liste(Utilisateur courant, Long eleveId, Long enseignementId, Long periodeId) {
        if (eleveId != null) {
            perimetre.exigerEleveVisible(courant, perimetre.eleveOu404(eleveId));
        }
        if (enseignementId != null && !perimetre.estAdmin(courant)) {
            Enseignement ens = perimetre.enseignementOu404(enseignementId);
            if (Utilisateur.PROFESSEUR.equals(courant.role)) {
                perimetre.exigerEnseignementDuProfesseur(courant, ens);
            } else {
                // ELEVE / PARENT : l'enseignement doit concerner une classe du perimetre
                if (!perimetre.classesAccessibles(courant).contains(ens.classeId)) {
                    throw new ErreurHttp(HttpStatus.NOT_FOUND, PerimetreAccesService.INTROUVABLE);
                }
            }
        }
        List<Note> resultat = notes.rechercher(eleveId, enseignementId, periodeId);
        if (!perimetre.estAdmin(courant)) {
            Set<Long> elevesPermis = perimetre.elevesAccessibles(courant).stream()
                    .map(e -> e.id).collect(Collectors.toSet());
            resultat = resultat.stream().filter(n -> elevesPermis.contains(n.eleveId)).toList();
        }
        return resultat.stream().map(n -> vueListe(n, courant)).toList();
    }

    @Transactional
    public ApiDtos.NoteVueListe creer(Utilisateur courant, ApiDtos.NoteRequete requete, HttpServletRequest http) {
        Enseignement ens = perimetre.enseignementOu404(requete.enseignementId());
        perimetre.exigerEnseignementDuProfesseur(courant, ens);
        Periode periode = referentiel.periodeOu404(requete.periodeId());
        exigerPeriodeOuverte(periode);
        var eleve = perimetre.eleveOu404(requete.eleveId());
        if (!eleve.classeId.equals(ens.classeId)) {
            throw new ErreurHttp(HttpStatus.BAD_REQUEST, "L eleve n appartient pas a cette classe.");
        }
        validerValeur(requete.valeur());
        validerCoefficient(requete.coefficient());
        if (requete.intitule() == null || requete.intitule().isBlank()) {
            throw new ErreurHttp(HttpStatus.BAD_REQUEST, "L intitule de la note est requis.");
        }
        if (requete.dateNote() == null
                || (periode.dateDebut != null && requete.dateNote().isBefore(periode.dateDebut))
                || (periode.dateFin != null && requete.dateNote().isAfter(periode.dateFin))) {
            throw new ErreurHttp(HttpStatus.BAD_REQUEST, "La date de la note doit etre comprise dans la periode.");
        }
        Note n = new Note();
        n.eleveId = eleve.id;
        n.enseignementId = ens.id;
        n.periodeId = periode.id;
        n.valeur = requete.valeur().setScale(2);
        n.coefficient = requete.coefficient().setScale(2);
        n.intitule = requete.intitule().trim();
        n.dateNote = requete.dateNote();
        n.commentaire = requete.commentaire();
        n.creePar = courant.id;
        n = notes.save(n);
        audit.journaliser(courant.id, "note_creee", "eleve " + eleve.id, n.intitule, http);
        return vueListe(n, courant);
    }

    @Transactional
    public ApiDtos.NoteVueListe modifier(Long id, ApiDtos.NoteModifRequete requete, Utilisateur courant,
                                         HttpServletRequest http) {
        Note n = noteOu404(id);
        exigerDroitEcriture(courant, n);
        Periode periode = referentiel.periodeOu404(n.periodeId);
        exigerPeriodeOuverte(periode);
        validerValeur(requete.valeur());
        validerCoefficient(requete.coefficient());
        if (requete.intitule() == null || requete.intitule().isBlank()) {
            throw new ErreurHttp(HttpStatus.BAD_REQUEST, "L intitule de la note est requis.");
        }
        if (requete.dateNote() == null
                || (periode.dateDebut != null && requete.dateNote().isBefore(periode.dateDebut))
                || (periode.dateFin != null && requete.dateNote().isAfter(periode.dateFin))) {
            throw new ErreurHttp(HttpStatus.BAD_REQUEST, "La date de la note doit etre comprise dans la periode.");
        }
        n.valeur = requete.valeur().setScale(2);
        n.coefficient = requete.coefficient().setScale(2);
        n.intitule = requete.intitule().trim();
        n.dateNote = requete.dateNote();
        n.commentaire = requete.commentaire();
        n.modifieLe = Instant.now();
        n = notes.save(n);
        audit.journaliser(courant.id, "note_modifiee", "note " + id, n.intitule, http);
        return vueListe(n, courant);
    }

    @Transactional
    public void supprimer(Long id, Utilisateur courant, HttpServletRequest http) {
        Note n = noteOu404(id);
        exigerDroitEcriture(courant, n);
        Periode periode = referentiel.periodeOu404(n.periodeId);
        exigerPeriodeOuverte(periode);
        notes.delete(n);
        audit.journaliser(courant.id, "note_supprimee", "note " + id, n.intitule, http);
    }

    // ---------- Regles partagees ----------

    static void exigerPeriodeOuverte(Periode periode) {
        if (!periode.ouverte) {
            throw new ErreurHttp(HttpStatus.CONFLICT, "Periode close, saisie impossible.");
        }
    }

    static void validerValeur(BigDecimal valeur) {
        if (valeur.compareTo(ZERO) < 0 || valeur.compareTo(VINGT) > 0
                || valeur.remainder(PAS).compareTo(ZERO) != 0) {
            throw new ErreurHttp(HttpStatus.BAD_REQUEST,
                    "La valeur doit etre un multiple de 0,25 compris entre 0 et 20.");
        }
    }

    static void validerCoefficient(BigDecimal coefficient) {
        if (coefficient.compareTo(COEF_MIN) < 0 || coefficient.compareTo(COEF_MAX) > 0
                || coefficient.remainder(PAS).compareTo(ZERO) != 0) {
            throw new ErreurHttp(HttpStatus.BAD_REQUEST,
                    "Le coefficient doit etre un multiple de 0,25 compris entre 0,5 et 5.");
        }
    }

    private void exigerDroitEcriture(Utilisateur courant, Note n) {
        if (perimetre.estAdmin(courant)) {
            return;
        }
        if (!courant.id.equals(n.creePar)) {
            throw new ErreurHttp(HttpStatus.NOT_FOUND, PerimetreAccesService.INTROUVABLE);
        }
        // Le professeur doit toujours enseigner l'enseignement lie a la note
        perimetre.exigerEnseignementDuProfesseur(courant, perimetre.enseignementOu404(n.enseignementId));
    }

    private Note noteOu404(Long id) {
        return notes.findById(id)
                .orElseThrow(() -> new ErreurHttp(HttpStatus.NOT_FOUND, PerimetreAccesService.INTROUVABLE));
    }

    private ApiDtos.NoteVueListe vueListe(Note n, Utilisateur courant) {
        Enseignement ens = perimetre.enseignementOu404(n.enseignementId);
        var eleve = perimetre.eleveOu404(n.eleveId);
        String matiere = referentiel.matiereOu404(ens.matiereId).libelle;
        return new ApiDtos.NoteVueListe(n.id, n.eleveId, eleve.nom, eleve.prenom, n.enseignementId, matiere,
                n.periodeId, n.valeur, n.coefficient, n.intitule, n.dateNote, n.commentaire, n.creePar);
    }
}
