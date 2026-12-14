package fr.scolaria.api;

import java.math.BigDecimal;
import java.util.List;

/** DTOs v3 : deliberation, Guardian AI, tableau de bord executif, recherche globale. */
public final class ApiDtosV3 {

    private ApiDtosV3() { }

    // ---------- Deliberation ----------
    public record DeliberationResultat(Long eleveId, String nom, String prenom, BigDecimal moyenne, int rang,
                                       int creditsObtenus, int creditsTotal, String mention, String decision,
                                       String conseilIa) { }

    public record DeliberationResume(int admis, int redoublants, int ajournes, int exclus) { }

    public record DeliberationVue(Long classeId, String classeLibelle, Long periodeId, String periodeLibelle,
                                  boolean statutValide, DeliberationResume resume,
                                  List<DeliberationResultat> resultats) { }

    // ---------- Guardian AI ----------
    public record AlerteVue(String type, String gravite, int score, String details) { }

    public record EleveGuardianVue(Long eleveId, String nom, String prenom, String classe, BigDecimal moyenne,
                                   BigDecimal moyennePrecedente, long absencesNonJustifiees, long absencesJustifiees,
                                   int risque, int engagement, int progression, List<AlerteVue> alertes) { }

    // ---------- Tableau de bord executif ----------
    public record KpiNiveau(String niveau, long effectif) { }

    public record PeriodeTendance(Long periodeId, String libelle, BigDecimal moyenne) { }

    public record TableauDeBordVue(long effectifGlobal, List<KpiNiveau> effectifParNiveau, long enseignants,
                                   long parentsActifs, BigDecimal tauxReussite, BigDecimal tauxAbsenteisme,
                                   long absencesNonJustifiees, long absencesTotal, BigDecimal tauxPaiement,
                                   long alertesCritiques, List<PeriodeTendance> tendances) { }

    // ---------- Recherche globale ----------
    public record ResultatRecherche(String type, Long id, String titre, String sousTitre) { }
}
