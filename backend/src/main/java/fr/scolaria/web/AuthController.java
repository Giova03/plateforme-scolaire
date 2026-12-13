package fr.scolaria.web;

import fr.scolaria.api.ApiDtosAuth;
import fr.scolaria.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints d'authentification (publics). */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService service;

    public AuthController(AuthService service) {
        this.service = service;
    }

    @PostMapping("/connexion")
    public ApiDtosAuth.SessionReponse connexion(@Valid @RequestBody ApiDtosAuth.ConnexionRequete requete,
                                                HttpServletRequest http) {
        return service.connexion(requete, http);
    }

    @PostMapping("/rafraichir")
    public ApiDtosAuth.SessionReponse rafraichir(@Valid @RequestBody ApiDtosAuth.RafraichissementRequete requete,
                                                 HttpServletRequest http) {
        return service.rafraichir(requete, http);
    }

    @PostMapping("/deconnexion")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deconnexion(@Valid @RequestBody ApiDtosAuth.DeconnexionRequete requete, HttpServletRequest http) {
        service.deconnexion(requete, http);
    }
}
