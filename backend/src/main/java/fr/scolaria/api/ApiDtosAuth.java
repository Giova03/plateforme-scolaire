package fr.scolaria.api;

import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.util.List;

/** DTO d'authentification et de profil. */
public final class ApiDtosAuth {

    private ApiDtosAuth() { }

    public record ConnexionRequete(@NotBlank String email, @NotBlank String motDePasse) { }

    public record RafraichissementRequete(@NotBlank String refreshToken) { }

    public record DeconnexionRequete(@NotBlank String refreshToken) { }

    public record ChangementMotDePasseRequete(@NotBlank String ancienMotDePasse, @NotBlank String nouveauMotDePasse) { }

    public record SessionReponse(String accessToken, String refreshToken, long expiresIn, UtilisateurResume utilisateur) { }

    public record UtilisateurResume(Long id, String email, String nom, String prenom, String role) { }

    public record ProfilReponse(Long id, String email, String nom, String prenom, String role, Instant dernierAcces,
                                ApiDtos.ClasseResume classe, List<ApiDtos.EnfantResume> enfants,
                                List<ApiDtos.EnseignementResume> enseignements) { }
}
