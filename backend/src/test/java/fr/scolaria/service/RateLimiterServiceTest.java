package fr.scolaria.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RateLimiterServiceTest {

    @Test
    void aucunEchecNestBloque() {
        RateLimiterService limiteur = new RateLimiterService();
        assertFalse(limiteur.bloque("a@scolaria.fr|1.2.3.4"));
    }

    @Test
    void neufEchecsNeBloquentPas() {
        RateLimiterService limiteur = new RateLimiterService();
        for (int i = 0; i < 9; i++) {
            limiteur.echec("a@scolaria.fr|1.2.3.4");
        }
        assertFalse(limiteur.bloque("a@scolaria.fr|1.2.3.4"));
    }

    @Test
    void dixEchecsBloquent() {
        RateLimiterService limiteur = new RateLimiterService();
        for (int i = 0; i < 10; i++) {
            limiteur.echec("a@scolaria.fr|1.2.3.4");
        }
        assertTrue(limiteur.bloque("a@scolaria.fr|1.2.3.4"));
    }

    @Test
    void leDelaiRestantEstPositifApresBlocage() {
        RateLimiterService limiteur = new RateLimiterService();
        for (int i = 0; i < 10; i++) {
            limiteur.echec("a@scolaria.fr|1.2.3.4");
        }
        assertTrue(limiteur.secondesRestantes("a@scolaria.fr|1.2.3.4") >= 1);
    }

    @Test
    void unSuccesRemetLeCompteur() {
        RateLimiterService limiteur = new RateLimiterService();
        for (int i = 0; i < 10; i++) {
            limiteur.echec("a@scolaria.fr|1.2.3.4");
        }
        limiteur.succes("a@scolaria.fr|1.2.3.4");
        assertFalse(limiteur.bloque("a@scolaria.fr|1.2.3.4"));
    }

    @Test
    void lesClesSontIndependantes() {
        RateLimiterService limiteur = new RateLimiterService();
        for (int i = 0; i < 10; i++) {
            limiteur.echec("a@scolaria.fr|1.2.3.4");
        }
        assertFalse(limiteur.bloque("b@scolaria.fr|1.2.3.4"));
        assertFalse(limiteur.bloque("a@scolaria.fr|5.6.7.8"));
    }
}
