package fr.scolaria.web;

import fr.scolaria.api.ApiDtosV3;
import fr.scolaria.service.GuardianService;
import fr.scolaria.service.PerimetreAccesService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

/** Guardian AI : scores de risque, engagement et progression + alertes pedagogiques. */
@RestController
@RequestMapping("/api/guardian")
public class GuardianController {

    private final GuardianService service;
    private final PerimetreAccesService perimetre;

    public GuardianController(GuardianService service, PerimetreAccesService perimetre) {
        this.service = service;
        this.perimetre = perimetre;
    }

    @GetMapping
    public List<ApiDtosV3.EleveGuardianVue> analyser(@RequestParam Long periodeId) {
        if (periodeId == null) {
            throw new fr.scolaria.erreur.ErreurHttp(org.springframework.http.HttpStatus.BAD_REQUEST,
                    "Le parametre periodeId est requis.");
        }
        return service.analyser(perimetre.courant(), periodeId);
    }
}
