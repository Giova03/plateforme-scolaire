package fr.scolaria.service;

import fr.scolaria.api.ApiDtos;
import fr.scolaria.depot.ClasseRepository;
import fr.scolaria.depot.EnseignementRepository;
import fr.scolaria.depot.MatiereRepository;
import fr.scolaria.depot.NoteRepository;
import fr.scolaria.depot.ProfesseurRepository;
import fr.scolaria.depot.UtilisateurRepository;
import fr.scolaria.entite.Classe;
import fr.scolaria.entite.Eleve;
import fr.scolaria.entite.Enseignement;
import fr.scolaria.entite.Matiere;
import fr.scolaria.entite.Note;
import fr.scolaria.entite.Periode;
import fr.scolaria.entite.Utilisateur;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Bulletin : moyenne par matiere puis moyenne generale ponderee (BigDecimal, HALF_UP, 2 decimales). */
@Service
public class BulletinService {

    private final NoteRepository notes;
    private final EnseignementRepository enseignements;
    private final MatiereRepository matieres;
    private final ProfesseurRepository professeurs;
    private final UtilisateurRepository utilisateurs;
    private final ClasseRepository classes;
    private final ReferentielService referentiel;
    private final PerimetreAccesService perimetre;

    public BulletinService(NoteRepository notes, EnseignementRepository enseignements, MatiereRepository matieres,
                           ProfesseurRepository professeurs, UtilisateurRepository utilisateurs,
                           ClasseRepository classes, ReferentielService referentiel,
                           PerimetreAccesService perimetre) {
        this.notes = notes;
        this.enseignements = enseignements;
        this.matieres = matieres;
        this.professeurs = professeurs;
        this.utilisateurs = utilisateurs;
        this.classes = classes;
        this.referentiel = referentiel;
        this.perimetre = perimetre;
    }

    @Transactional(readOnly = true)
    public ApiDtos.BulletinVue bulletin(Utilisateur courant, Long eleveId, Long periodeId) {
        Periode periode = referentiel.periodeOu404(periodeId);
        Eleve eleve = perimetre.eleveOu404(eleveId);
        perimetre.exigerEleveVisible(courant, eleve);
        Classe classe = classes.findById(eleve.classeId).orElse(null);
        var eleveResume = new ApiDtos.EleveResumeBulletin(eleve.id, eleve.prenom, eleve.nom,
                classe == null ? null : new ApiDtos.ClasseResume(classe.id, classe.libelle));
        var periodeVue = new ApiDtos.PeriodeVue(periode.id, periode.libelle, periode.anneeScolaire,
                periode.dateDebut, periode.dateFin, periode.ouverte);

        List<Note> notesEleve = notes.findByEleveIdAndPeriodeId(eleveId, periodeId);
        if (notesEleve.isEmpty()) {
            return new ApiDtos.BulletinVue(eleveResume, periodeVue, List.of(), null);
        }
        Map<Long, List<Note>> parEnseignement = new LinkedHashMap<>();
        for (Note n : notesEleve) {
            parEnseignement.computeIfAbsent(n.enseignementId, k -> new ArrayList<>()).add(n);
        }
        List<ApiDtos.BulletinLigne> lignes = new ArrayList<>();
        BigDecimal sommePonderee = BigDecimal.ZERO;
        BigDecimal sommeCoefficientsGlobale = BigDecimal.ZERO;
        for (Map.Entry<Long, List<Note>> entree : parEnseignement.entrySet()) {
            Enseignement ens = enseignements.findById(entree.getKey()).orElse(null);
            if (ens == null) {
                continue;
            }
            Matiere matiere = matieres.findById(ens.matiereId).orElse(null);
            List<Note> listeNotes = entree.getValue().stream()
                    .sorted(Comparator.comparing((Note n) -> n.dateNote).thenComparing(n -> n.id))
                    .toList();
            BigDecimal sommePondereeMatiere = BigDecimal.ZERO;
            BigDecimal sommeCoefficients = BigDecimal.ZERO;
            for (Note n : listeNotes) {
                sommePondereeMatiere = sommePondereeMatiere.add(n.valeur.multiply(n.coefficient));
                sommeCoefficients = sommeCoefficients.add(n.coefficient);
            }
            // Invariant : sommeCoefficients > 0 (coefficient valide 0,5-5 controle a la saisie + CHECK SQL V1).
            BigDecimal moyenneMatiere = sommePondereeMatiere.divide(sommeCoefficients, 2, RoundingMode.HALF_UP);
            ApiDtos.PersonneResume prof = professeurs.findById(ens.professeurId)
                    .flatMap(p -> utilisateurs.findById(p.utilisateurId))
                    .map(u -> new ApiDtos.PersonneResume(u.id, u.nom, u.prenom))
                    .orElse(null);
            lignes.add(new ApiDtos.BulletinLigne(
                    matiere == null ? null : new ApiDtos.MatiereResume(matiere.id, matiere.libelle),
                    prof,
                    listeNotes.stream().map(n -> new ApiDtos.NoteVue(n.id, n.valeur, n.coefficient, n.intitule,
                            n.dateNote, n.commentaire)).toList(),
                    moyenneMatiere,
                    sommeCoefficients.setScale(2, RoundingMode.HALF_UP)));
            // Moyenne generale : cumul des valeurs brutes (pas de double arrondi), arrondi unique HALF_UP a la fin.
            sommePonderee = sommePonderee.add(sommePondereeMatiere);
            sommeCoefficientsGlobale = sommeCoefficientsGlobale.add(sommeCoefficients);
        }
        lignes.sort(Comparator.comparing(l -> l.matiere() == null ? "" : l.matiere().libelle()));
        BigDecimal moyenneGenerale = sommeCoefficientsGlobale.signum() == 0 ? null
                : sommePonderee.divide(sommeCoefficientsGlobale, 2, RoundingMode.HALF_UP);
        return new ApiDtos.BulletinVue(eleveResume, periodeVue, List.copyOf(lignes), moyenneGenerale);
    }
}
