package fr.scolaria.erreur;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Toutes les erreurs de l'API au format RFC 7807, en francais. */
@RestControllerAdvice
public class GestionnaireErreursApi {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail validation(MethodArgumentNotValidException ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Demande invalide.");
        List<Map<String, String>> erreurs = ex.getBindingResult().getFieldErrors().stream()
                .map(f -> {
                    Map<String, String> m = new HashMap<>();
                    m.put("champ", f.getField());
                    m.put("message", f.getDefaultMessage() == null ? "Valeur invalide." : f.getDefaultMessage());
                    return m;
                })
                .toList();
        pd.setProperty("erreurs", erreurs);
        return pd;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail illisible(HttpMessageNotReadableException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Demande invalide.");
    }

    @ExceptionHandler(org.springframework.web.bind.MissingServletRequestParameterException.class)
    public ProblemDetail parametreManquant(org.springframework.web.bind.MissingServletRequestParameterException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "Parametre requis manquant : " + ex.getParameterName() + ".");
    }

    @ExceptionHandler(org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class)
    public ProblemDetail typeInvalide(org.springframework.web.method.annotation.MethodArgumentTypeMismatchException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Demande invalide.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail integrite(DataIntegrityViolationException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Conflit de donnees.");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> tout(Exception ex) {
        if (ex instanceof ResponseStatusException rse) {
            String detail = rse.getReason() == null ? detailParDefaut(rse.getStatusCode().value()) : rse.getReason();
            ProblemDetail pd = ProblemDetail.forStatusAndDetail(rse.getStatusCode(), detail);
            return ResponseEntity.status(rse.getStatusCode()).headers(rse.getHeaders()).body(pd);
        }
        org.slf4j.Logger logger = org.slf4j.LoggerFactory.getLogger(GestionnaireErreursApi.class);
        logger.error("Erreur inattendue", ex);
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
                "Erreur interne du serveur.");
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(pd);
    }

    private static String detailParDefaut(int statut) {
        return switch (statut) {
            case 400 -> "Demande invalide.";
            case 401 -> "Authentification requise.";
            case 403 -> "Acces refuse.";
            case 404 -> "Ressource introuvable.";
            case 409 -> "Conflit de donnees.";
            default -> "Erreur inattendue.";
        };
    }
}
