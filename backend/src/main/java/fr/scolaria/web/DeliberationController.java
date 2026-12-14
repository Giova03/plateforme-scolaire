package fr.scolaria.web;

import fr.scolaria.api.ApiDtosV3;
import fr.scolaria.service.DeliberationService;
import fr.scolaria.service.PerimetreAccesService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

/** Deliberation : apercu/simulation (direction et professeurs) et validation (direction). */
@RestController
@RequestMapping("/api/deliberations")
public class DeliberationController {

    private final DeliberationService service;
    private final PerimetreAccesService perimetre;

    public DeliberationController(DeliberationService service, PerimetreAccesService perimetre) {
        this.service = service;
        this.perimetre = perimetre;
    }

    @GetMapping
    public ApiDtosV3.DeliberationVue apercu(@RequestParam Long classeId, @RequestParam Long periodeId) {
        if (classeId == null || periodeId == null) {
            throw new fr.scolaria.erreur.ErreurHttp(org.springframework.http.HttpStatus.BAD_REQUEST,
                    "Les parametres classeId et periodeId sont requis.");
        }
        return service.apercu(perimetre.courant(), classeId, periodeId);
    }

    @PostMapping("/valider")
    public ApiDtosV3.DeliberationVue valider(@RequestParam Long classeId, @RequestParam Long periodeId,
                                             HttpServletRequest http) {
        if (classeId == null || periodeId == null) {
            throw new fr.scolaria.erreur.ErreurHttp(org.springframework.http.HttpStatus.BAD_REQUEST,
                    "Les parametres classeId et periodeId sont requis.");
        }
        return service.valider(perimetre.courant(), classeId, periodeId, http);
    }
}
