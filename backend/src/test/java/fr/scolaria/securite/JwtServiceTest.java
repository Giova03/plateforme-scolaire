package fr.scolaria.securite;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String SECRET = "cle-de-test-scolaria-32-caracteres-minimum";

    @Test
    void emetEtVerifieUnJetonValide() {
        JwtService jwt = new JwtService(SECRET, 900);
        String jeton = jwt.emettre(17L, "ELEVE");
        assertEquals(17L, jwt.verifier(jeton));
    }

    @Test
    void expirationConfigurable() {
        JwtService jwt = new JwtService(SECRET, 900);
        assertEquals(900L, jwt.expirationSecondes());
        JwtService court = new JwtService(SECRET, 60);
        assertEquals(60L, court.expirationSecondes());
    }

    @Test
    void unJetonFalsifieEstRefuse() {
        JwtService jwt = new JwtService(SECRET, 900);
        String jeton = jwt.emettre(1L, "ADMIN");
        String falsifie = jeton.substring(0, jeton.length() - 4) + "AAAA";
        assertNull(jwt.verifier(falsifie));
    }

    @Test
    void unJetonFabriqueAvecUneAutreCleEstRefuse() {
        JwtService jwtA = new JwtService(SECRET, 900);
        JwtService jwtB = new JwtService("autre-cle-totalement-differente-32-caracteres!", 900);
        assertNull(jwtB.verifier(jwtA.emettre(1L, "ADMIN")));
    }

    @Test
    void unSecretTropCourtEstRefuse() {
        assertThrows(IllegalStateException.class, () -> new JwtService("trop-court", 900));
    }
}
