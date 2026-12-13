package fr.scolaria.web;

import fr.scolaria.api.ApiDtos;
import fr.scolaria.service.PerimetreAccesService;
import fr.scolaria.service.UtilisateurService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Gestion des comptes utilisateurs (ADMIN uniquement, controle par SecuriteConfig). */
@RestController
@RequestMapping("/api/utilisateurs")
public class UtilisateurController {

    private final UtilisateurService service;
    private final PerimetreAccesService perimetre;

    public UtilisateurController(UtilisateurService service, PerimetreAccesService perimetre) {
        this.service = service;
        this.perimetre = perimetre;
    }

    @GetMapping
    public ApiDtos.PageReponse<ApiDtos.UtilisateurVue> liste(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String role,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int taille) {
        return service.liste(q, role, page, Math.min(Math.max(taille, 1), 100));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiDtos.UtilisateurVue creer(@Valid @RequestBody ApiDtos.UtilisateurAdminRequete requete,
                                        HttpServletRequest http) {
        return service.creer(requete, perimetre.courant(), http);
    }

    @GetMapping("/{id}")
    public ApiDtos.UtilisateurVue detail(@PathVariable Long id) {
        return service.detail(id);
    }

    @PutMapping("/{id}")
    public ApiDtos.UtilisateurVue modifier(@PathVariable Long id,
                                           @Valid @RequestBody ApiDtos.UtilisateurModifRequete requete,
                                           HttpServletRequest http) {
        return service.modifier(id, requete, perimetre.courant(), http);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id, HttpServletRequest http) {
        service.supprimer(id, perimetre.courant(), http);
    }
}
