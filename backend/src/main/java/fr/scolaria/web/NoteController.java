package fr.scolaria.web;

import fr.scolaria.api.ApiDtos;
import fr.scolaria.service.NoteService;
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
import java.util.List;

/** Notes : consultation filtree (portee) et saisie professeur avec regles metier. */
@RestController
@RequestMapping("/api/notes")
public class NoteController {

    private final NoteService service;
    private final PerimetreAccesService perimetre;

    public NoteController(NoteService service, PerimetreAccesService perimetre) {
        this.service = service;
        this.perimetre = perimetre;
    }

    @GetMapping
    public List<ApiDtos.NoteVueListe> liste(
            @RequestParam(required = false) Long eleveId,
            @RequestParam(required = false) Long enseignementId,
            @RequestParam(required = false) Long periodeId) {
        return service.liste(perimetre.courant(), eleveId, enseignementId, periodeId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiDtos.NoteVueListe creer(@Valid @RequestBody ApiDtos.NoteRequete requete, HttpServletRequest http) {
        return service.creer(perimetre.courant(), requete, http);
    }

    @PutMapping("/{id}")
    public ApiDtos.NoteVueListe modifier(@PathVariable Long id, @Valid @RequestBody ApiDtos.NoteModifRequete requete,
                                         HttpServletRequest http) {
        return service.modifier(id, requete, perimetre.courant(), http);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id, HttpServletRequest http) {
        service.supprimer(id, perimetre.courant(), http);
    }
}
