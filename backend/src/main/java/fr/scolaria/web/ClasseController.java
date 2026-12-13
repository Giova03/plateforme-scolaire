package fr.scolaria.web;

import fr.scolaria.api.ApiDtos;
import fr.scolaria.service.ClasseService;
import fr.scolaria.service.PerimetreAccesService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

/** Classes : liste pour tous, creation ADMIN, detail avec portee. */
@RestController
@RequestMapping("/api/classes")
public class ClasseController {

    private final ClasseService service;
    private final PerimetreAccesService perimetre;

    public ClasseController(ClasseService service, PerimetreAccesService perimetre) {
        this.service = service;
        this.perimetre = perimetre;
    }

    @GetMapping
    public List<ApiDtos.ClasseVue> liste() {
        return service.liste();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiDtos.ClasseVue creer(@Valid @RequestBody ApiDtos.ClasseRequete requete, HttpServletRequest http) {
        return service.creer(requete, perimetre.courant(), http);
    }

    @GetMapping("/{id}")
    public ApiDtos.ClasseDetailVue detail(@PathVariable Long id) {
        return service.detail(id, perimetre.courant());
    }
}
