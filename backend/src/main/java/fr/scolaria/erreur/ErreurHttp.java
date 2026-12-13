package fr.scolaria.erreur;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Exception HTTP avec message RFC 7807 en francais. */
public class ErreurHttp extends ResponseStatusException {

    private final HttpHeaders entetes;

    public ErreurHttp(HttpStatus statut, String detail) {
        super(statut, detail);
        this.entetes = new HttpHeaders();
    }

    public ErreurHttp(HttpStatus statut, String detail, long retryApresSecondes) {
        super(statut, detail);
        this.entetes = new HttpHeaders();
        this.entetes.add("Retry-After", String.valueOf(retryApresSecondes));
    }

    @Override
    public HttpHeaders getHeaders() {
        return entetes;
    }
}
