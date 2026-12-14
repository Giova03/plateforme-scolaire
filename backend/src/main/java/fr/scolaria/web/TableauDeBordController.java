package fr.scolaria.web;

import fr.scolaria.api.ApiDtosV3;
import fr.scolaria.service.PerimetreAccesService;
import fr.scolaria.service.TableauDeBordService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Tableau de bord executif de la direction (ADMIN). */
@RestController
@RequestMapping("/api/tableau-de-bord")
public class TableauDeBordController {

    private final TableauDeBordService service;
    private final PerimetreAccesService perimetre;

    public TableauDeBordController(TableauDeBordService service, PerimetreAccesService perimetre) {
        this.service = service;
        this.perimetre = perimetre;
    }

    @GetMapping
    public ApiDtosV3.TableauDeBordVue vue() {
        return service.vue(perimetre.courant());
    }
}
