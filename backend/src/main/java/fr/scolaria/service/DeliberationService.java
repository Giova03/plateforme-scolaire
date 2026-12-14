package fr.scolaria.service;

import fr.scolaria.api.ApiDtosV3;
import fr.scolaria.depot.ClasseRepository;
import fr.scolaria.depot.DeliberationRepository;
import fr.scolaria.depot.EleveRepository;
import fr.scolaria.depot.EnseignementRepository;
import fr.scolaria.depot.MatiereRepository;
import fr.scolaria.depot.NoteRepository;
import fr.scolaria.depot.PeriodeRepository;
import fr.scolaria.depot.ResultatDeliberationRepository;
import fr.scolaria.entite.Classe;
import fr.scolaria.entite.Deliberation;
import fr.scolaria.entite.Eleve;
import fr.scolaria.entite.Enseignement;
import fr.scolaria.entite.Matiere;
import fr.scolaria.entite.Note;
import fr.scolaria.entite.Periode;
import fr.scolaria.entite.ResultatDeliberation;
import fr.scolaria.entite.Utilisateur;
import fr.scolaria.erreur.ErreurHttp;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Moteur de deliberation : moyenne generale par eleve (valeurs brutes, arrondi unique HALF_UP),
 * rangs avec ex-aequo (classement competition : 1, 1, 3), credits par matieres validees
 * (moyenne matiere >= 10), decisions selon seuils parametrables, conseils pedagogiques
 * deterministes (l'enrichissement LLM est une couche optionnelle documentee dans le dossier v3).
 */
@Service
public class DeliberationService {

    private final EleveRepository eleves;
    private final NoteRepository notes;
    private final ClasseRepository classes;
    private final PeriodeRepository periodes;
    private final EnseignementRepository enseignements;
    private final MatiereRepository matieres;
    private final PerimetreAccesService perimetre;
    private final DeliberationRepository deliberations;
    private final ResultatDeliberationRepository resultats;
    private final AuditLogService audit;

    public DeliberationService(EleveRepository eleves, NoteRepository notes, ClasseRepository classes,
                               PeriodeRepository periodes, EnseignementRepository enseignements,
                               MatiereRepository matieres, PerimetreAccesService perimetre,
                               DeliberationRepository deliberations, ResultatDeliberationRepository resultats,
                               AuditLogService audit) {
        this.eleves = eleves;
        this.notes = notes;
        this.classes = classes;
        this.periodes = periodes;
        this.enseignements = enseignements;
        this.matieres = matieres;
        this.perimetre = perimetre;
        this.deliberations = deliberations;
        this.resultats = resultats;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public ApiDtosV3.DeliberationVue apercu(Utilisateur courant, Long classeId, Long periodeId) {
        verifierAcces(courant, classeId);
        Periode periode = periodeOu404(periodeId);
        Classe classe = classeOu404(classeId);
        List<Resultat> calcules = calculer(classeId, periodeId);
        boolean validee = deliberations.existsByClasseIdAndPeriodeIdAndStatut(classeId, periodeId, Deliberation.VALIDE);
        return vue(classe, periode, calcules, validee);
    }

    @Transactional
    public ApiDtosV3.DeliberationVue valider(Utilisateur courant, Long classeId, Long periodeId, HttpServletRequest http) {
        verifierAcces(courant, classeId);
        if (!perimetre.estAdmin(courant)) {
            throw new ErreurHttp(HttpStatus.FORBIDDEN, "Seule la direction peut valider une deliberation.");
        }
        Periode periode = periodeOu404(periodeId);
        Classe classe = classeOu404(classeId);
        List<Resultat> calcules = calculer(classeId, periodeId);
        if (calcules.isEmpty()) {
            throw new ErreurHttp(HttpStatus.CONFLICT, "Aucune note saisie pour cette classe et cette periode.");
        }
        Deliberation d = deliberations.findByClasseIdAndPeriodeId(classeId, periodeId).orElse(null);
        if (d == null) {
            d = new Deliberation();
            d.classeId = classeId;
            d.periodeId = periodeId;
        }
        d.statut = Deliberation.VALIDE;
        d.valideePar = courant.id;
        d.valideeLe = java.time.Instant.now();
        d = deliberations.save(d);
        resultats.deleteByDeliberationId(d.id);
        for (Resultat r : calcules) {
            ResultatDeliberation rd = new ResultatDeliberation();
            rd.deliberationId = d.id;
            rd.eleveId = r.eleve.id;
            rd.moyenne = r.moyenne;
            rd.rang = r.rang;
            rd.creditsObtenus = r.creditsObtenus;
            rd.creditsTotal = r.creditsTotal;
            rd.mention = r.mention;
            rd.decision = r.decision;
            rd.conseilIa = conseil(r, r.precedente, r.matieresFaibles);
            resultats.save(rd);
        }
        audit.journaliser(courant.id, "deliberation_validee", "classe " + classeId,
                "periode " + periodeId + ", " + calcules.size() + " eleves", http);
        return vue(classe, periode, calcules, true);
    }

    // ---------- Calcul ----------

    /** Liste triee par moyenne decroissante avec rangs ex-aequo. */
    private List<Resultat> calculer(Long classeId, Long periodeId) {
        List<Eleve> listeEleves = eleves.findByClasseIdOrderByNomAscPrenomAsc(classeId);
        if (listeEleves.isEmpty()) {
            return List.of();
        }
        Set<Long> idsEleves = listeEleves.stream().map(e -> e.id).collect(java.util.stream.Collectors.toSet());
        List<Note> notesPeriode = notes.findByPeriodeId(periodeId).stream()
                .filter(n -> idsEleves.contains(n.eleveId))
                .toList();
        if (notesPeriode.isEmpty()) {
            return List.of();
        }
        Map<Long, Map<Long, List<Note>>> parEleve = new LinkedHashMap<>();
        for (Note n : notesPeriode) {
            parEleve.computeIfAbsent(n.eleveId, k -> new LinkedHashMap<>())
                    .computeIfAbsent(n.enseignementId, k -> new ArrayList<>()).add(n);
        }
        Map<Long, BigDecimal> moyennesPrecedentes = moyennesPeriodePrecedente(periodeId, idsEleves);
        Map<Long, String> libellesMatieres = libellesMatieres(notesPeriode);

        List<Resultat> calcules = new ArrayList<>();
        for (Eleve e : listeEleves) {
            Map<Long, List<Note>> parEnseignement = parEleve.get(e.id);
            if (parEnseignement == null) {
                continue;
            }
            BigDecimal sommePonderee = BigDecimal.ZERO;
            BigDecimal sommeCoefficients = BigDecimal.ZERO;
            int creditsObtenus = 0;
            int creditsTotal = 0;
            List<String> matieresFaibles = new ArrayList<>();
            for (Map.Entry<Long, List<Note>> entree : parEnseignement.entrySet()) {
                BigDecimal sp = BigDecimal.ZERO;
                BigDecimal sc = BigDecimal.ZERO;
                for (Note n : entree.getValue()) {
                    sp = sp.add(n.valeur.multiply(n.coefficient));
                    sc = sc.add(n.coefficient);
                }
                BigDecimal moyenneMatiere = sp.divide(sc, 2, RoundingMode.HALF_UP);
                sommePonderee = sommePonderee.add(sp);
                sommeCoefficients = sommeCoefficients.add(sc);
                creditsTotal += sc.intValue();
                if (moyenneMatiere.compareTo(BigDecimal.TEN) >= 0) {
                    creditsObtenus += sc.intValue();
                } else {
                    String libelle = libellesMatieres.getOrDefault(entree.getKey(), "matiere " + entree.getKey());
                    matieresFaibles.add(libelle);
                }
            }
            BigDecimal moyenne = sommePonderee.divide(sommeCoefficients, 2, RoundingMode.HALF_UP);
            BigDecimal precedente = moyennesPrecedentes.get(e.id);
            calcules.add(new Resultat(e, moyenne, creditsObtenus, creditsTotal,
                    decision(moyenne), mention(moyenne), precedente, matieresFaibles));
        }
        // Rangs ex-aequo : meme moyenne = meme rang, le suivant reprend son rang de classement.
        calcules.sort(Comparator.comparing((Resultat r) -> r.moyenne).reversed());
        for (int i = 0; i < calcules.size(); i++) {
            calcules.get(i).rang = i + 1;
            if (i > 0 && calcules.get(i).moyenne.compareTo(calcules.get(i - 1).moyenne) == 0) {
                calcules.get(i).rang = calcules.get(i - 1).rang;
            }
        }
        return calcules;
    }

    private Map<Long, BigDecimal> moyennesPeriodePrecedente(Long periodeId, Set<Long> idsEleves) {
        List<Periode> toutes = periodes.findAllByOrderByAnneeScolaireAscDateDebutAsc();
        Periode courante = toutes.stream().filter(p -> p.id.equals(periodeId)).findFirst().orElse(null);
        if (courante == null) {
            return Map.of();
        }
        int index = toutes.indexOf(courante);
        if (index <= 0) {
            return Map.of();
        }
        Periode precedente = toutes.get(index - 1);
        Map<Long, BigDecimal> moyennes = new HashMap<>();
        Map<Long, BigDecimal[]> cumulsLocaux = new HashMap<>();
        for (Note n : notes.findByPeriodeId(precedente.id)) {
            if (!idsEleves.contains(n.eleveId)) {
                continue;
            }
            BigDecimal[] cumul = cumulsLocaux.computeIfAbsent(n.eleveId, k -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
            cumul[0] = cumul[0].add(n.valeur.multiply(n.coefficient));
            cumul[1] = cumul[1].add(n.coefficient);
        }
        for (Map.Entry<Long, BigDecimal[]> entree : cumulsLocaux.entrySet()) {
            if (entree.getValue()[1].signum() > 0) {
                moyennes.put(entree.getKey(), entree.getValue()[0].divide(entree.getValue()[1], 2, RoundingMode.HALF_UP));
            }
        }
        return moyennes;
    }

    private Map<Long, String> libellesMatieres(List<Note> notesPeriode) {
        List<Long> idsEnseignements = notesPeriode.stream().map(n -> n.enseignementId).distinct().toList();
        Map<Long, String> libelles = new HashMap<>();
        for (Enseignement en : enseignements.findAllById(idsEnseignements)) {
            matieres.findById(en.matiereId).ifPresent(m -> libelles.put(en.id, m.libelle));
        }
        return libelles;
    }

    private String decision(BigDecimal moyenne) {
        if (moyenne.compareTo(BigDecimal.TEN) >= 0) {
            return ResultatDeliberation.ADMIS;
        }
        if (moyenne.compareTo(new BigDecimal("8.00")) >= 0) {
            return ResultatDeliberation.REDOUBLANT;
        }
        if (moyenne.compareTo(new BigDecimal("6.00")) >= 0) {
            return ResultatDeliberation.AJOURNE;
        }
        return ResultatDeliberation.EXCLU;
    }

    static String mention(BigDecimal moyenne) {
        if (moyenne.compareTo(new BigDecimal("16.00")) >= 0) {
            return "Tres bien";
        }
        if (moyenne.compareTo(new BigDecimal("14.00")) >= 0) {
            return "Bien";
        }
        if (moyenne.compareTo(new BigDecimal("12.00")) >= 0) {
            return "Assez bien";
        }
        if (moyenne.compareTo(BigDecimal.TEN) >= 0) {
            return "Passable";
        }
        return "Insuffisant";
    }

    private String conseil(Resultat r, BigDecimal precedente, List<String> matieresFaibles) {
        BigDecimal delta = precedente == null ? null : r.moyenne.subtract(precedente);
        switch (r.decision) {
            case ResultatDeliberation.EXCLU -> {
                return "Accompagnement pedagogique renforce indispensable : soutien prioritaire en "
                        + (matieresFaibles.isEmpty() ? "l'ensemble des matieres" : resumeMatieres(matieresFaibles)) + ".";
            }
            case ResultatDeliberation.AJOURNE -> {
                return "Accompagnement pedagogique conseille : soutien organise en "
                        + (matieresFaibles.isEmpty() ? "l'ensemble des matieres" : resumeMatieres(matieresFaibles)) + ".";
            }
            case ResultatDeliberation.REDOUBLANT -> {
                if (delta != null && delta.signum() > 0) {
                    return "Passage exceptionnel envisageable : progression de "
                            + delta.setScale(2, RoundingMode.HALF_UP).toPlainString()
                            + " points constatee sur la periode precedente.";
                }
                return "Redoublement conseille : consolidations necessaires avant la classe suivante.";
            }
            default -> {
                if (r.moyenne.compareTo(new BigDecimal("16.00")) >= 0) {
                    return "Parcours d'excellence : envisager un encadrement specifique pour eleves brillants.";
                }
                if (delta != null && delta.compareTo(new BigDecimal("-2")) <= 0) {
                    return "Admis sous vigilance : baisse de "
                            + delta.abs().setScale(2, RoundingMode.HALF_UP).toPlainString()
                            + " points a surveiller a la prochaine periode.";
                }
                return null;
            }
        }
    }

    private String resumeMatieres(List<String> matieres) {
        return matieres.stream().limit(3).reduce((a, b) -> a + ", " + b).orElse("l'ensemble des matieres");
    }

    // ---------- Helpers ----------

    private void verifierAcces(Utilisateur courant, Long classeId) {
        if (perimetre.estAdmin(courant)) {
            return;
        }
        if (!Utilisateur.PROFESSEUR.equals(courant.role) || !perimetre.professeurEnseigneClasse(courant, classeId)) {
            throw new ErreurHttp(HttpStatus.NOT_FOUND, PerimetreAccesService.INTROUVABLE);
        }
    }

    private Periode periodeOu404(Long periodeId) {
        return periodes.findById(periodeId)
                .orElseThrow(() -> new ErreurHttp(HttpStatus.NOT_FOUND, PerimetreAccesService.INTROUVABLE));
    }

    private Classe classeOu404(Long classeId) {
        return classes.findById(classeId)
                .orElseThrow(() -> new ErreurHttp(HttpStatus.NOT_FOUND, PerimetreAccesService.INTROUVABLE));
    }

    private ApiDtosV3.DeliberationVue vue(Classe classe, Periode periode, List<Resultat> calcules, boolean validee) {
        List<ApiDtosV3.DeliberationResultat> liste = calcules.stream()
                .map(r -> new ApiDtosV3.DeliberationResultat(r.eleve.id, r.eleve.nom, r.eleve.prenom,
                        r.moyenne, r.rang, r.creditsObtenus, r.creditsTotal, r.mention, r.decision,
                        conseil(r, r.precedente, r.matieresFaibles)))
                .toList();
        int admis = 0, redoublants = 0, ajournes = 0, exclus = 0;
        for (ApiDtosV3.DeliberationResultat r : liste) {
            switch (r.decision()) {
                case ResultatDeliberation.ADMIS -> admis++;
                case ResultatDeliberation.REDOUBLANT -> redoublants++;
                case ResultatDeliberation.AJOURNE -> ajournes++;
                default -> exclus++;
            }
        }
        return new ApiDtosV3.DeliberationVue(classe.id, classe.libelle, periode.id, periode.libelle, validee,
                new ApiDtosV3.DeliberationResume(admis, redoublants, ajournes, exclus), liste);
    }

    /** Nombre d'eleves having moyenne, pour le pilotage (map par classe). */
    public Map<Long, BigDecimal> moyennesParClasse(Long classeId, Long periodeId) {
        Map<Long, BigDecimal> resultat = new TreeMap<>();
        for (Resultat r : calculer(classeId, periodeId)) {
            resultat.put(r.eleve.id, r.moyenne);
        }
        return resultat;
    }

    /** Moyennes generales par eleve pour une periode et un ensemble d'eleves (utilise par Guardian). */
    public Map<Long, BigDecimal> moyennesGlobales(Long periodeId, Set<Long> idsEleves) {
        Map<Long, BigDecimal[]> cumulParEleve = new HashMap<>();
        for (Note n : notes.findByPeriodeId(periodeId)) {
            if (!idsEleves.contains(n.eleveId)) {
                continue;
            }
            BigDecimal[] cumul = cumulParEleve.computeIfAbsent(n.eleveId, k -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
            cumul[0] = cumul[0].add(n.valeur.multiply(n.coefficient));
            cumul[1] = cumul[1].add(n.coefficient);
        }
        Map<Long, BigDecimal> moyennes = new HashMap<>();
        for (Map.Entry<Long, BigDecimal[]> entree : cumulParEleve.entrySet()) {
            if (entree.getValue()[1].signum() > 0) {
                moyennes.put(entree.getKey(), entree.getValue()[0].divide(entree.getValue()[1], 2, RoundingMode.HALF_UP));
            }
        }
        return moyennes;
    }

    /** Resultat interne de calcul (avant projection DTO). */
    static final class Resultat {
        final Eleve eleve;
        final BigDecimal moyenne;
        final int creditsObtenus;
        final int creditsTotal;
        final String decision;
        final String mention;
        final BigDecimal precedente;
        final List<String> matieresFaibles;
        int rang;

        Resultat(Eleve eleve, BigDecimal moyenne, int creditsObtenus, int creditsTotal,
                 String decision, String mention, BigDecimal precedente, List<String> matieresFaibles) {
            this.eleve = eleve;
            this.moyenne = moyenne;
            this.creditsObtenus = creditsObtenus;
            this.creditsTotal = creditsTotal;
            this.decision = decision;
            this.mention = mention;
            this.precedente = precedente;
            this.matieresFaibles = matieresFaibles;
        }
    }
}
