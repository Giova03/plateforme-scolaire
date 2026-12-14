package fr.scolaria.service;

import fr.scolaria.api.ApiDtosV3;
import fr.scolaria.depot.AbsenceRepository;
import fr.scolaria.depot.AlerteRepository;
import fr.scolaria.depot.EleveRepository;
import fr.scolaria.depot.NoteRepository;
import fr.scolaria.depot.PeriodeRepository;
import fr.scolaria.depot.ScoreGuardianRepository;
import fr.scolaria.entite.Absence;
import fr.scolaria.entite.Alerte;
import fr.scolaria.entite.Classe;
import fr.scolaria.entite.Eleve;
import fr.scolaria.entite.Note;
import fr.scolaria.entite.Periode;
import fr.scolaria.entite.ScoreGuardian;
import fr.scolaria.entite.Utilisateur;
import fr.scolaria.erreur.ErreurHttp;
import fr.scolaria.depot.ClasseRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Scolaria Guardian AI — moteur de surveillance pedagogique deterministe.
 *
 * Formules (documentees dans le dossier de conception v3, section 12) :
 *   risque      = borne(0..100, composanteBaisse + composanteNiveau + composanteAbsences)
 *                 avec composanteBaisse   = min(45, max(0, precedente - actuelle) * 3)
 *                      composanteNiveau   = min(40, max(0, 10 - actuelle) * 4)
 *                      composanteAbsences = min(30, nonJustifiees * 3 + justifiees)
 *   engagement  = borne(0..100, 100 - nonJustifiees * 6 - justifiees * 2 + bonus si progression positive)
 *   progression = 50 (neutre si pas de reference) sinon borne(0..100, 50 + deltaMoyenne * 10)
 *
 * Alertes dedupliquees par (eleve, periode, type) ; la regenerations met a jour score et details.
 * Les composantes sont volontairement lineaires et explicables : chaque alerte porte sa justification.
 */
@Service
public class GuardianService {

    static final int SEUIL_RISQUE_VEILLE = 40;
    static final int SEUIL_RISQUE_CRITIQUE = 65;
    static final int SEUIL_DELTA_VEILLE = -2;
    static final int SEUIL_DELTA_CRITIQUE = -4;
    static final long SEUIL_ABSENCES_VEILLE = 5;
    static final long SEUIL_ABSENCES_CRITIQUE = 10;
    static final BigDecimal SEUIL_ECHEC = new BigDecimal("8.00");

    private final NoteRepository notes;
    private final AbsenceRepository absences;
    private final AlerteRepository alertes;
    private final ScoreGuardianRepository scores;
    private final EleveRepository eleves;
    private final PeriodeRepository periodes;
    private final ClasseRepository classes;
    private final PerimetreAccesService perimetre;

    public GuardianService(NoteRepository notes, AbsenceRepository absences, AlerteRepository alertes,
                           ScoreGuardianRepository scores, EleveRepository eleves, PeriodeRepository periodes,
                           ClasseRepository classes, PerimetreAccesService perimetre) {
        this.notes = notes;
        this.absences = absences;
        this.alertes = alertes;
        this.scores = scores;
        this.eleves = eleves;
        this.periodes = periodes;
        this.classes = classes;
        this.perimetre = perimetre;
    }

    @Transactional
    public List<ApiDtosV3.EleveGuardianVue> analyser(Utilisateur courant, Long periodeId) {
        Periode periode = periodeOu404(periodeId);
        List<Eleve> perimetreEleves = perimetre.elevesAccessibles(courant);
        if (perimetreEleves.isEmpty()) {
            return List.of();
        }
        Set<Long> ids = new HashSet<>();
        perimetreEleves.forEach(e -> ids.add(e.id));
        Map<Long, Eleve> parId = new HashMap<>();
        perimetreEleves.forEach(e -> parId.put(e.id, e));

        // Moyennes actuelle et precedente (moteur de deliberation, calcul sur valeurs brutes)
        Map<Long, BigDecimal> moyennesActuelles = moyennes(periodeId, ids);
        Map<Long, BigDecimal> moyennesPrecedentes = moyennesPrecedentes(periode.id, ids);

        // Absences dans les bornes de la periode
        List<Absence> absencesPeriode = absences.findByEleveIdInAndDateAbsBetween(ids, periode.dateDebut, periode.dateFin);
        Map<Long, long[]> compteAbsences = new HashMap<>();
        for (Absence a : absencesPeriode) {
            long[] compte = compteAbsences.computeIfAbsent(a.eleveId, k -> new long[2]);
            if (a.justifiee) {
                compte[1]++;
            } else {
                compte[0]++;
            }
        }

        // Alertes existantes pour deduplication
        Map<String, Alerte> alertesExistantes = new HashMap<>();
        for (Alerte a : alertes.findByEleveIdInAndPeriodeId(ids, periodeId)) {
            alertesExistantes.put(a.eleveId + "|" + a.type, a);
        }

        List<ApiDtosV3.EleveGuardianVue> vues = new ArrayList<>();
        for (Long eleveId : ids) {
            Eleve e = parId.get(eleveId);
            if (e == null) {
                continue;
            }
            BigDecimal moyenne = moyennesActuelles.get(eleveId);
            BigDecimal precedente = moyennesPrecedentes.get(eleveId);
            long[] compte = compteAbsences.getOrDefault(eleveId, new long[2]);
            int risque = scoreRisque(moyenne, precedente, compte[0], compte[1]);
            int engagement = scoreEngagement(compte[0], compte[1], moyenne, precedente);
            int progression = scoreProgression(moyenne, precedente);

            upsertScore(eleveId, periodeId, risque, engagement, progression);
            List<ApiDtosV3.AlerteVue> alertesEleve = upsertAlertes(eleveId, periodeId, risque, engagement,
                    moyenne, precedente, compte[0], alertesExistantes);

            Classe classe = classes.findById(e.classeId).orElse(null);
            vues.add(new ApiDtosV3.EleveGuardianVue(e.id, e.nom, e.prenom,
                    classe == null ? null : classe.libelle, moyenne, precedente,
                    compte[0], compte[1], risque, engagement, progression, alertesEleve));
        }
        vues.sort(Comparator.comparingInt(ApiDtosV3.EleveGuardianVue::risque).reversed()
                .thenComparing(v -> v.nom()));
        return vues;
    }

    // ---------- Scores ----------

    static int borne(int valeur) {
        return Math.max(0, Math.min(100, valeur));
    }

    static int scoreRisque(BigDecimal moyenne, BigDecimal precedente, long nonJustifiees, long justifiees) {
        int baisse = 0;
        if (moyenne != null && precedente != null) {
            baisse = (int) Math.min(45, Math.max(0, precedente.subtract(moyenne).doubleValue()) * 3);
        }
        int niveau = 0;
        if (moyenne != null) {
            niveau = (int) Math.min(40, Math.max(0, 10 - moyenne.doubleValue()) * 4);
        }
        int composanteAbsences = (int) Math.min(30, nonJustifiees * 3 + justifiees);
        return borne(baisse + niveau + composanteAbsences);
    }

    static int scoreEngagement(long nonJustifiees, long justifiees, BigDecimal moyenne, BigDecimal precedente) {
        int bonus = (moyenne != null && precedente != null
                && moyenne.subtract(precedente).signum() > 0) ? 10 : 0;
        return borne((int) (100 - nonJustifiees * 6 - justifiees * 2 + bonus));
    }

    static int scoreProgression(BigDecimal moyenne, BigDecimal precedente) {
        if (moyenne == null || precedente == null) {
            return 50;
        }
        return borne((int) Math.round(50 + moyenne.subtract(precedente).doubleValue() * 10));
    }

    // ---------- Alertes ----------

    private List<ApiDtosV3.AlerteVue> upsertAlertes(Long eleveId, Long periodeId, int risque, int engagement,
                                                    BigDecimal moyenne, BigDecimal precedente, long nonJustifiees,
                                                    Map<String, Alerte> existantes) {
        List<Alerte> liste = new ArrayList<>();
        BigDecimal delta = (moyenne != null && precedente != null) ? moyenne.subtract(precedente) : null;

        if (delta != null) {
            String gravite = delta.intValue() <= SEUIL_DELTA_CRITIQUE ? "CRITIQUE" : "VEILLE";
            if (delta.intValue() <= SEUIL_DELTA_VEILLE) {
                liste.add(alerter(eleveId, periodeId, Alerte.BAISSE_RESULTATS, gravite, risque,
                        "Moyenne " + moyenne.toPlainString() + " contre " + precedente.toPlainString()
                                + " a la periode precedente (baisse de " + delta.abs().toPlainString() + " points).",
                        existantes));
            }
        }
        if (nonJustifiees >= SEUIL_ABSENCES_VEILLE) {
            String gravite = nonJustifiees >= SEUIL_ABSENCES_CRITIQUE ? "CRITIQUE" : "VEILLE";
            liste.add(alerter(eleveId, periodeId, Alerte.ABSENCES, gravite, risque,
                    nonJustifiees + " absences non justifiees sur la periode.", existantes));
        }
        if (moyenne != null && moyenne.compareTo(SEUIL_ECHEC) < 0) {
            liste.add(alerter(eleveId, periodeId, Alerte.ECHEC, "CRITIQUE", risque,
                    "Moyenne generale " + moyenne.toPlainString() + " inferieure au seuil d'echec (8).", existantes));
        }
        if (risque >= SEUIL_RISQUE_CRITIQUE && nonJustifiees >= 3 && (delta == null || delta.signum() <= 0)) {
            liste.add(alerter(eleveId, periodeId, Alerte.DECROCHAGE, "CRITIQUE", risque,
                    "Score de risque " + risque + " : baisse des resultats et absences cumulees. "
                            + "Un entretien avec la famille est recommande.", existantes));
        }
        List<ApiDtosV3.AlerteVue> vues = new ArrayList<>();
        for (Alerte a : liste) {
            vues.add(new ApiDtosV3.AlerteVue(a.type, a.gravite, a.score, a.details));
        }
        vues.sort(Comparator.comparing(ApiDtosV3.AlerteVue::gravite).reversed());
        return vues;
    }

    private Alerte alerter(Long eleveId, Long periodeId, String type, String gravite, int score,
                           String details, Map<String, Alerte> existantes) {
        Alerte a = existantes.get(eleveId + "|" + type);
        if (a == null) {
            a = new Alerte();
            a.eleveId = eleveId;
            a.periodeId = periodeId;
            a.type = type;
        }
        a.gravite = gravite;
        a.score = score;
        a.details = details;
        return alertes.save(a);
    }

    private void upsertScore(Long eleveId, Long periodeId, int risque, int engagement, int progression) {
        ScoreGuardian s = scores.findByEleveIdAndPeriodeId(eleveId, periodeId).orElse(null);
        if (s == null) {
            s = new ScoreGuardian();
            s.eleveId = eleveId;
            s.periodeId = periodeId;
        }
        s.risque = risque;
        s.engagement = engagement;
        s.progression = progression;
        s.calculeLe = Instant.now();
        scores.save(s);
    }

    // ---------- Moyennes ----------

    private Map<Long, BigDecimal> moyennes(Long periodeId, Set<Long> ids) {
        Map<Long, BigDecimal[]> cumuls = new HashMap<>();
        for (Note n : notes.findByPeriodeId(periodeId)) {
            if (!ids.contains(n.eleveId)) {
                continue;
            }
            BigDecimal[] cumul = cumuls.computeIfAbsent(n.eleveId, k -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
            cumul[0] = cumul[0].add(n.valeur.multiply(n.coefficient));
            cumul[1] = cumul[1].add(n.coefficient);
        }
        Map<Long, BigDecimal> moyennes = new HashMap<>();
        for (Map.Entry<Long, BigDecimal[]> e : cumuls.entrySet()) {
            if (e.getValue()[1].signum() > 0) {
                moyennes.put(e.getKey(), e.getValue()[0].divide(e.getValue()[1], 2, RoundingMode.HALF_UP));
            }
        }
        return moyennes;
    }

    private Map<Long, BigDecimal> moyennesPrecedentes(Long periodeId, Set<Long> ids) {
        List<Periode> toutes = periodes.findAllByOrderByAnneeScolaireAscDateDebutAsc();
        Periode courante = toutes.stream().filter(p -> p.id.equals(periodeId)).findFirst().orElse(null);
        if (courante == null) {
            return Map.of();
        }
        int index = toutes.indexOf(courante);
        if (index <= 0) {
            return Map.of();
        }
        return moyennes(toutes.get(index - 1).id, ids);
    }

    private Periode periodeOu404(Long periodeId) {
        return periodes.findById(periodeId)
                .orElseThrow(() -> new ErreurHttp(HttpStatus.NOT_FOUND, PerimetreAccesService.INTROUVABLE));
    }
}
