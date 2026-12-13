package fr.scolaria.securite;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;
import java.util.Map;

/** Emission et validation des jetons d'acces JWT (HS256). */
@Component
public class JwtService {

    private final SecretKey cle;
    private final Duration ttl;

    public JwtService(@Value("${scolaria.jwt-secret}") String secret,
                      @Value("${scolaria.access-ttl-secondes}") long ttlSecondes) {
        byte[] octets = secret.getBytes(StandardCharsets.UTF_8);
        if (octets.length < 32) {
            throw new IllegalStateException("JWT_SECRET doit contenir au moins 32 caracteres.");
        }
        this.cle = Keys.hmacShaKeyFor(octets);
        this.ttl = Duration.ofSeconds(ttlSecondes);
    }

    public String emettre(long utilisateurId, String role) {
        Date maintenant = new Date();
        return Jwts.builder()
                .subject(String.valueOf(utilisateurId))
                .claims(Map.of("role", role))
                .issuedAt(maintenant)
                .expiration(new Date(maintenant.getTime() + ttl.toMillis()))
                .signWith(cle)
                .compact();
    }

    public long expirationSecondes() {
        return ttl.getSeconds();
    }

    /** @return l'id utilisateur si le jeton est valide, sinon null. */
    public Long verifier(String jeton) {
        try {
            Claims claims = Jwts.parser().verifyWith(cle).build()
                    .parseSignedClaims(jeton).getPayload();
            return Long.parseLong(claims.getSubject());
        } catch (Exception e) {
            return null;
        }
    }
}
