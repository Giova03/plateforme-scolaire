package fr.scolaria.web;

import fr.scolaria.api.ApiDtos;
import fr.scolaria.service.EdtService;
import fr.scolaria.service.PerimetreAccesService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

/** Emploi du temps : portee selon le role. */
@RestController
public class EdtController {

    private final EdtService service;
    private final PerimetreAccesService perimetre;

    public EdtController(EdtService service, PerimetreAccesService perimetre) {
        this.service = service;
        this.perimetre = perimetre;
    }

    @GetMapping("/api/emploi-du-temps")
    public List<ApiDtos.CreneauVue> creneaux(@RequestParam(required = false) Long classeId) {
        return service.creneaux(perimetre.courant(), classeId);
    }
}
