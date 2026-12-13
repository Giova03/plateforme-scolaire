package fr.scolaria.securite;

import fr.scolaria.depot.UtilisateurRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.List;

/** Filtre d'authentification JWT Bearer. */
@Component
public class FiltreJwt extends OncePerRequestFilter {

    private final JwtService jwt;
    private final UtilisateurRepository utilisateurs;

    public FiltreJwt(JwtService jwt, UtilisateurRepository utilisateurs) {
        this.jwt = jwt;
        this.utilisateurs = utilisateurs;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest requete, HttpServletResponse reponse, FilterChain chaine)
            throws ServletException, IOException {
        String entete = requete.getHeader("Authorization");
        if (entete != null && entete.startsWith("Bearer ") && SecurityContextHolder.getContext().getAuthentication() == null) {
            Long id = jwt.verifier(entete.substring(7));
            if (id != null) {
                utilisateurs.findById(id).filter(u -> u.actif).ifPresent(u -> {
                    var auth = new UsernamePasswordAuthenticationToken(
                            String.valueOf(u.id), null,
                            List.of(new SimpleGrantedAuthority("ROLE_" + u.role)));
                    auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(requete));
                    SecurityContextHolder.getContext().setAuthentication(auth);
                });
            }
        }
        chaine.doFilter(requete, reponse);
    }
}
