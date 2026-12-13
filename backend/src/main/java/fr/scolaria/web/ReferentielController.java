package fr.scolaria.web;

import fr.scolaria.api.ApiDtos;
import fr.scolaria.service.ReferentielService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

/** Referentiel : matieres et periodes (lecture, authentifie). */
@RestController
public class ReferentielController {

    private final ReferentielService service;

    public ReferentielController(ReferentielService service) {
        this.service = service;
    }

    @GetMapping("/api/matieres")
    public List<ApiDtos.MatiereVue> matieres() {
        return service.matieres();
    }

    @GetMapping("/api/periodes")
    public List<ApiDtos.PeriodeVue> periodes() {
        return service.periodes();
    }
}
