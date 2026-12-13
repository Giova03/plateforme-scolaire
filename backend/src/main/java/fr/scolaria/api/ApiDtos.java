package fr.scolaria.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Ensemble des DTO metier (records imbriques). */
public final class ApiDtos {

    private ApiDtos() { }

    // ---------- Pagination ----------
    public record PageReponse<T>(List<T> contenu, int page, int taille, long total, int totalPages) { }

    // ---------- Resume partagés ----------
    public record ClasseResume(Long id, String libelle) { }
    public record MatiereResume(Long id, String libelle) { }
    public record PersonneResume(Long id, String nom, String prenom) { }
    public record PersonneRole(Long id, String nom, String prenom, String role) { }
    public record EleveLigne(Long id, String nom, String prenom) { }
    public record EnfantResume(Long id, String nom, String prenom, String classe) { }
    public record EnseignementResume(Long id, MatiereResume matiere, ClasseResume classe, long effectif) { }

    // ---------- Utilisateurs (ADMIN) ----------
    public record UtilisateurAdminRequete(@NotBlank @Email String email, @NotBlank String motDePasse,
                                          @NotBlank String nom, @NotBlank String prenom, @NotBlank String role) { }
    public record UtilisateurModifRequete(@NotBlank @Email String email, @NotBlank String nom,
                                          @NotBlank String prenom, @NotBlank String role, boolean actif) { }
    public record UtilisateurVue(Long id, String email, String nom, String prenom, String role, boolean actif,
                                 Instant creeLe, Instant dernierAcces) { }

    // ---------- Classes ----------
    public record ClasseRequete(@NotBlank @Size(max = 40) String libelle, @NotBlank @Size(max = 20) String niveau,
                                @NotBlank @Size(max = 9) String anneeScolaire, Long professeurPrincipalId) { }
    public record ClasseVue(Long id, String libelle, String niveau, String anneeScolaire,
                            PersonneResume professeurPrincipal, long effectif) { }
    public record ClasseDetailVue(Long id, String libelle, String niveau, String anneeScolaire,
                                  PersonneResume professeurPrincipal, List<EleveLigne> eleves) { }

    // ---------- Referentiel ----------
    public record MatiereVue(Long id, String libelle, String code) { }
    public record PeriodeVue(Long id, String libelle, String anneeScolaire, LocalDate dateDebut,
                             LocalDate dateFin, boolean ouverte) { }

    // ---------- Eleves ----------
    public record EleveRequete(@NotBlank String prenom, @NotBlank String nom, LocalDate dateNaissance,
                               @Size(max = 1) String sexe, @NotNull Long classeId, String emailCompte,
                               String motDePasseCompte) { }
    public record EleveModifRequete(@NotBlank String prenom, @NotBlank String nom, LocalDate dateNaissance,
                                    @Size(max = 1) String sexe, @NotNull Long classeId) { }
    public record EleveVue(Long id, String prenom, String nom, LocalDate dateNaissance, String sexe,
                           ClasseResume classe) { }

    // ---------- Bulletin ----------
    public record BulletinVue(EleveResumeBulletin eleve, PeriodeVue periode, List<BulletinLigne> lignes,
                              BigDecimal moyenneGenerale) { }
    public record EleveResumeBulletin(Long id, String prenom, String nom, ClasseResume classe) { }
    public record BulletinLigne(MatiereResume matiere, PersonneResume professeur, List<NoteVue> notes,
                                BigDecimal moyenneMatiere, BigDecimal sommeCoefficients) { }
    public record NoteVue(Long id, BigDecimal valeur, BigDecimal coefficient, String intitule,
                          LocalDate dateNote, String commentaire) { }

    // ---------- Notes ----------
    public record NoteRequete(@NotNull Long eleveId, @NotNull Long enseignementId, @NotNull Long periodeId,
                              @NotNull BigDecimal valeur, @NotNull BigDecimal coefficient,
                              @NotBlank @Size(max = 120) String intitule, @NotNull LocalDate dateNote,
                              @Size(max = 500) String commentaire) { }
    public record NoteModifRequete(@NotNull BigDecimal valeur, @NotNull BigDecimal coefficient,
                                   @NotBlank @Size(max = 120) String intitule, @NotNull LocalDate dateNote,
                                   @Size(max = 500) String commentaire) { }
    public record NoteVueListe(Long id, Long eleveId, String eleveNom, String elevePrenom, Long enseignementId,
                               String matiere, Long periodeId, BigDecimal valeur, BigDecimal coefficient,
                               String intitule, LocalDate dateNote, String commentaire, Long creeParId) { }

    // ---------- Emploi du temps ----------
    public record CreneauVue(Long id, int jour, String heureDebut, String heureFin, MatiereResume matiere,
                             PersonneResume professeur, String salle, ClasseResume classe) { }

    // ---------- Messagerie ----------
    public record MessageRequete(@NotNull Long destinataireId, @NotBlank @Size(max = 150) String objet,
                                 @NotBlank @Size(max = 5000) String contenu, Long reponseAId) { }
    public record MessageVue(Long id, UUID filUuid, String objet, String contenu, PersonneRole expediteur,
                             PersonneRole destinataire, boolean lu, Instant creeLe, Long reponseAId) { }
    public record FilVue(UUID filUuid, String sujet, List<MessageVue> messages) { }
    public record DestinataireVue(Long id, String nom, String prenom, String role) { }
}
