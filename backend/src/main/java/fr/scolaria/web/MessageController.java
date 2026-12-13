package fr.scolaria.web;

import fr.scolaria.api.ApiDtos;
import fr.scolaria.service.MessageService;
import fr.scolaria.service.PerimetreAccesService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import java.util.UUID;

/** Messagerie interne (roles ADMIN, PROFESSEUR, PARENT — les eleves sont bloques). */
@RestController
@RequestMapping("/api/messages")
public class MessageController {

    private final MessageService service;
    private final PerimetreAccesService perimetre;

    public MessageController(MessageService service, PerimetreAccesService perimetre) {
        this.service = service;
        this.perimetre = perimetre;
    }

    @GetMapping
    public ApiDtos.PageReponse<ApiDtos.MessageVue> boite(
            @RequestParam(defaultValue = "recus") String boite,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int taille) {
        return service.boite(perimetre.courant(), boite, page, Math.min(Math.max(taille, 1), 100));
    }

    @GetMapping("/non-lus")
    public long nonLus() {
        return service.nonLus(perimetre.courant());
    }

    @GetMapping("/destinataires")
    public List<ApiDtos.DestinataireVue> destinataires() {
        return service.destinataires(perimetre.courant());
    }

    @GetMapping("/fil/{filUuid}")
    public ApiDtos.FilVue fil(@PathVariable UUID filUuid) {
        return service.fil(perimetre.courant(), filUuid);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiDtos.MessageVue envoyer(@Valid @RequestBody ApiDtos.MessageRequete requete, HttpServletRequest http) {
        return service.envoyer(perimetre.courant(), requete, http);
    }

    @GetMapping("/{id}")
    public ApiDtos.MessageVue detail(@PathVariable Long id) {
        return service.detail(perimetre.courant(), id);
    }

    @PostMapping("/{id}/lecture")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void marquerLu(@PathVariable Long id) {
        service.marquerLu(perimetre.courant(), id);
    }
}
