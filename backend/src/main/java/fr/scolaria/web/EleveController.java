package fr.scolaria.web;

import fr.scolaria.api.ApiDtos;
import fr.scolaria.service.BulletinService;
import fr.scolaria.service.EleveService;
import fr.scolaria.service.PerimetreAccesService;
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

/** Eleves : liste et detail avec portee (anti-IDOR), bulletin par periode. */
@RestController
@RequestMapping("/api/eleves")
public class EleveController {

    private final EleveService service;
    private final BulletinService bulletins;
    private final PerimetreAccesService perimetre;

    public EleveController(EleveService service, BulletinService bulletins, PerimetreAccesService perimetre) {
        this.service = service;
        this.bulletins = bulletins;
        this.perimetre = perimetre;
    }

    @GetMapping
    public ApiDtos.PageReponse<ApiDtos.EleveVue> liste(
            @RequestParam(required = false) Long classeId,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int taille) {
        return service.liste(perimetre.courant(), classeId, q, page, Math.min(Math.max(taille, 1), 100));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiDtos.EleveVue creer(@Valid @RequestBody ApiDtos.EleveRequete requete, HttpServletRequest http) {
        return service.creer(requete, perimetre.courant(), http);
    }

    @GetMapping("/{id}")
    public ApiDtos.EleveVue detail(@PathVariable Long id) {
        return service.detail(id, perimetre.courant());
    }

    @PutMapping("/{id}")
    public ApiDtos.EleveVue modifier(@PathVariable Long id, @Valid @RequestBody ApiDtos.EleveModifRequete requete,
                                     HttpServletRequest http) {
        return service.modifier(id, requete, perimetre.courant(), http);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id, HttpServletRequest http) {
        service.supprimer(id, perimetre.courant(), http);
    }

    @GetMapping("/{id}/bulletin")
    public ApiDtos.BulletinVue bulletin(@PathVariable Long id, @RequestParam Long periodeId) {
        return bulletins.bulletin(perimetre.courant(), id, periodeId);
    }
}
