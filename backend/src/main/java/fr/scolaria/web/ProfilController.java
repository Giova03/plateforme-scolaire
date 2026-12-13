package fr.scolaria.web;

import fr.scolaria.api.ApiDtosAuth;
import fr.scolaria.service.AuthService;
import fr.scolaria.service.PerimetreAccesService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Profil de l'utilisateur connecte. */
@RestController
@RequestMapping("/api/profil")
public class ProfilController {

    private final AuthService service;
    private final PerimetreAccesService perimetre;

    public ProfilController(AuthService service, PerimetreAccesService perimetre) {
        this.service = service;
        this.perimetre = perimetre;
    }

    @GetMapping
    public ApiDtosAuth.ProfilReponse profil() {
        return service.profil(perimetre.courant());
    }

    @PutMapping("/mot-de-passe")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void motDePasse(@Valid @RequestBody ApiDtosAuth.ChangementMotDePasseRequete requete,
                           HttpServletRequest http) {
        service.changerMotDePasse(perimetre.courant(), requete, http);
    }
}
