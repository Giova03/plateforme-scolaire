package fr.scolaria.web;

import fr.scolaria.api.ApiDtosV3;
import fr.scolaria.service.PerimetreAccesService;
import fr.scolaria.service.RechercheService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

/** Recherche globale CTRL+K, resultats scelles au perimetre du role courant. */
@RestController
@RequestMapping("/api/recherche")
public class RechercheController {

    private final RechercheService service;
    private final PerimetreAccesService perimetre;

    public RechercheController(RechercheService service, PerimetreAccesService perimetre) {
        this.service = service;
        this.perimetre = perimetre;
    }

    @GetMapping
    public List<ApiDtosV3.ResultatRecherche> rechercher(@RequestParam(required = false) String q) {
        return service.rechercher(perimetre.courant(), q);
    }
}
