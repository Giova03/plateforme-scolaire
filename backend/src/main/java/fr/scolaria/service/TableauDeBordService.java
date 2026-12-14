package fr.scolaria.service;

import fr.scolaria.api.ApiDtosV3;
import fr.scolaria.depot.AbsenceRepository;
import fr.scolaria.depot.AlerteRepository;
import fr.scolaria.depot.ClasseRepository;
import fr.scolaria.depot.EleveRepository;
import fr.scolaria.depot.FraisRepository;
import fr.scolaria.depot.NoteRepository;
import fr.scolaria.depot.PaiementRepository;
import fr.scolaria.depot.PeriodeRepository;
import fr.scolaria.depot.ProfesseurRepository;
import fr.scolaria.depot.UtilisateurRepository;
import fr.scolaria.entite.Alerte;
import fr.scolaria.entite.Classe;
import fr.scolaria.entite.Periode;
import fr.scolaria.entite.Utilisateur;
import fr.scolaria.erreur.ErreurHttp;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Tableau de bord executif : KPI direction (effectifs, reussite, assiduite, finance, alertes, tendances). */
@Service
public class TableauDeBordService {

    private static final int FENETRE_PARENTS_ACTIFS_JOURS = 30;

    private final EleveRepository eleves;
    private final ClasseRepository classes;
    private final ProfesseurRepository professeurs;
    private final UtilisateurRepository utilisateurs;
    private final NoteRepository notes;
    private final PeriodeRepository periodes;
    private final AbsenceRepository absences;
    private final FraisRepository frais;
    private final PaiementRepository paiements;
    private final AlerteRepository alertes;
    private final PerimetreAccesService perimetre;

    public TableauDeBordService(EleveRepository eleves, ClasseRepository classes, ProfesseurRepository professeurs,
                                UtilisateurRepository utilisateurs, NoteRepository notes, PeriodeRepository periodes,
                                AbsenceRepository absences, FraisRepository frais, PaiementRepository paiements,
                                AlerteRepository alertes, PerimetreAccesService perimetre) {
        this.eleves = eleves;
        this.classes = classes;
        this.professeurs = professeurs;
        this.utilisateurs = utilisateurs;
        this.notes = notes;
        this.periodes = periodes;
        this.absences = absences;
        this.frais = frais;
        this.paiements = paiements;
        this.alertes = alertes;
        this.perimetre = perimetre;
    }

    @Transactional(readOnly = true)
    public ApiDtosV3.TableauDeBordVue vue(Utilisateur courant) {
        if (!perimetre.estAdmin(courant)) {
            throw new ErreurHttp(HttpStatus.FORBIDDEN, "Accès refuse.");
        }
        long effectifGlobal = eleves.count();

        Map<String, Long> parNiveau = new TreeMap<>();
        for (Classe c : classes.findAll()) {
            parNiveau.merge(c.niveau, (long) eleves.countByClasseId(c.id), Long::sum);
        }
        List<ApiDtosV3.KpiNiveau> effectifParNiveau = parNiveau.entrySet().stream()
                .map(e -> new ApiDtosV3.KpiNiveau(e.getKey(), e.getValue())).toList();

        long nbEnseignants = professeurs.count();
        Instant limite = Instant.now().minus(Duration.ofDays(FENETRE_PARENTS_ACTIFS_JOURS));
        long parentsActifs = utilisateurs.countByRoleAndDernierAccesAfter(Utilisateur.PARENT, limite);

        Periode periodeReference = periodeAvecNotes();
        BigDecimal tauxReussite = BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP);
        if (periodeReference != null) {
            Map<Long, BigDecimal[]> cumuls = new HashMap<>();
            for (var n : notes.findByPeriodeId(periodeReference.id)) {
                BigDecimal[] c = cumuls.computeIfAbsent(n.eleveId, k -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
                c[0] = c[0].add(n.valeur.multiply(n.coefficient));
                c[1] = c[1].add(n.coefficient);
            }
            long total = 0;
            long admis = 0;
            for (Map.Entry<Long, BigDecimal[]> e : cumuls.entrySet()) {
                if (e.getValue()[1].signum() <= 0) {
                    continue;
                }
                total++;
                BigDecimal moyenne = e.getValue()[0].divide(e.getValue()[1], 2, RoundingMode.HALF_UP);
                if (moyenne.compareTo(BigDecimal.TEN) >= 0) {
                    admis++;
                }
            }
            if (total > 0) {
                tauxReussite = BigDecimal.valueOf(admis * 100L)
                        .divide(BigDecimal.valueOf(total), 1, RoundingMode.HALF_UP);
            }
        }

        long absTotal = 0;
        long absNonJustifiees = 0;
        BigDecimal tauxAbsenteisme = BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP);
        if (periodeReference != null) {
            var liste = absences.findByDateAbsBetween(periodeReference.dateDebut, periodeReference.dateFin);
            absTotal = liste.size();
            absNonJustifiees = liste.stream().filter(a -> !a.justifiee).count();
            if (absTotal > 0) {
                tauxAbsenteisme = BigDecimal.valueOf(absNonJustifiees * 100L)
                        .divide(BigDecimal.valueOf(absTotal), 1, RoundingMode.HALF_UP);
            }
        }

        BigDecimal du = frais.sommeDue(fr.scolaria.entite.FraisScolarite.ANNULE);
        BigDecimal paye = paiements.sommeEncaissee();
        BigDecimal tauxPaiement = BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP);
        if (du.signum() > 0) {
            tauxPaiement = paye.multiply(BigDecimal.valueOf(100))
                    .divide(du, 1, RoundingMode.HALF_UP);
        }

        long alertesCritiques = alertes.countByStatutAndGravite("OUVERTE", "CRITIQUE");

        List<ApiDtosV3.PeriodeTendance> tendances = new ArrayList<>();
        for (Periode p : periodes.findAllByOrderByAnneeScolaireAscDateDebutAsc()) {
            BigDecimal[] cumul = new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO};
            Map<Long, BigDecimal[]> parEleve = new LinkedHashMap<>();
            for (var n : notes.findByPeriodeId(p.id)) {
                BigDecimal[] c = parEleve.computeIfAbsent(n.eleveId, k -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
                c[0] = c[0].add(n.valeur.multiply(n.coefficient));
                c[1] = c[1].add(n.coefficient);
            }
            BigDecimal sommeMoyennes = BigDecimal.ZERO;
            long nbEleves = 0;
            for (Map.Entry<Long, BigDecimal[]> e : parEleve.entrySet()) {
                if (e.getValue()[1].signum() <= 0) {
                    continue;
                }
                sommeMoyennes = sommeMoyennes.add(e.getValue()[0].divide(e.getValue()[1], 2, RoundingMode.HALF_UP));
                nbEleves++;
            }
            if (nbEleves > 0) {
                tendances.add(new ApiDtosV3.PeriodeTendance(p.id, p.libelle,
                        sommeMoyennes.divide(BigDecimal.valueOf(nbEleves), 2, RoundingMode.HALF_UP)));
            }
        }

        return new ApiDtosV3.TableauDeBordVue(effectifGlobal, effectifParNiveau, nbEnseignants, parentsActifs,
                tauxReussite, tauxAbsenteisme, absNonJustifiees, absTotal, tauxPaiement, alertesCritiques, tendances);
    }

    /** Derniere periode (ordre annee puis debut) contenant au moins une note ; null si aucune. */
    private Periode periodeAvecNotes() {
        List<Periode> toutes = periodes.findAllByOrderByAnneeScolaireAscDateDebutAsc();
        for (int i = toutes.size() - 1; i >= 0; i--) {
            if (notes.countByPeriodeId(toutes.get(i).id) > 0) {
                return toutes.get(i);
            }
        }
        return null;
    }
}
