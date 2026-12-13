package fr.scolaria.securite;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import java.io.IOException;

/** Reponses RFC 7807 en francais pour les erreurs d'authentification et d'autorisation. */
public final class ReponsesSecurite {

    private ReponsesSecurite() { }

    static void ecrire(HttpServletRequest requete, HttpServletResponse reponse, HttpStatus statut,
                       String titre, String detail) throws IOException {
        reponse.setStatus(statut.value());
        reponse.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        reponse.setCharacterEncoding("UTF-8");
        reponse.setHeader("Cache-Control", "no-store");
        String instance = requete.getRequestURI();
        reponse.getWriter().write("{\"type\":\"about:blank\",\"title\":\"" + echapper(titre)
                + "\",\"status\":" + statut.value() + ",\"detail\":\"" + echapper(detail)
                + "\",\"instance\":\"" + echapper(instance) + "\"}");
    }

    /** Echappement JSON strict (guillemets, antislash, caracteres de controle) pour un corps RFC 7807 sur. */
    private static String echapper(String valeur) {
        StringBuilder sb = new StringBuilder(valeur.length() + 8);
        for (char c : valeur.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }

    public static class EntreeNonAuthentifiee implements AuthenticationEntryPoint {
        @Override
        public void commence(HttpServletRequest requete, HttpServletResponse reponse,
                             AuthenticationException exception) throws IOException {
            ecrire(requete, reponse, HttpStatus.UNAUTHORIZED, "Non authentifie.", "Authentification requise.");
        }
    }

    public static class RefusAcces implements AccessDeniedHandler {
        @Override
        public void handle(HttpServletRequest requete, HttpServletResponse reponse,
                           AccessDeniedException exception) throws IOException {
            ecrire(requete, reponse, HttpStatus.FORBIDDEN, "Acces refuse.", "Acces refuse.");
        }
    }
}
