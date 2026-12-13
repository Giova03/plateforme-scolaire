package fr.scolaria.web;

import fr.scolaria.api.ApiDtos;
import fr.scolaria.service.AuthService;
import fr.scolaria.service.PerimetreAccesService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

/** Enseignements du professeur connecte. */
@RestController
public class EnseignementController {

    private final AuthService service;
    private final PerimetreAccesService perimetre;

    public EnseignementController(AuthService service, PerimetreAccesService perimetre) {
        this.service = service;
        this.perimetre = perimetre;
    }

    @GetMapping("/api/mes-enseignements")
    public List<ApiDtos.EnseignementResume> mesEnseignements() {
        var profil = service.profil(perimetre.courant());
        return profil.enseignements() == null ? List.of() : profil.enseignements();
    }
}
