package fr.scolaria.service;

import fr.scolaria.entite.Periode;
import fr.scolaria.erreur.ErreurHttp;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

/** Regles metier des notes : bornes, pas de 0,25, coefficient, periode. */
class NoteServiceTest {

    private static BigDecimal d(String v) { return new BigDecimal(v); }

    // ---------- Valeurs ----------

    @Test
    void zeroEstAccepte() { NoteService.validerValeur(d("0")); }

    @Test
    void vingtEstAccepte() { NoteService.validerValeur(d("20")); }

    @Test
    void unQuartEstAccepte() { NoteService.validerValeur(d("15.25")); }

    @Test
    void uneValeurNonMultipleDeQuartEstRefusee() {
        ResponseStatusException e = assertThrows(ErreurHttp.class, () -> NoteService.validerValeur(d("15.3")));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatusCode());
    }

    @Test
    void uneValeurNegativeEstRefusee() {
        assertThrows(ErreurHttp.class, () -> NoteService.validerValeur(d("-0.25")));
    }

    @Test
    void uneValeurAuDelaDeVingtEstRefusee() {
        assertThrows(ErreurHttp.class, () -> NoteService.validerValeur(d("20.25")));
    }

    // ---------- Coefficients ----------

    @Test
    void coefficientMinimalAccepte() { NoteService.validerCoefficient(d("0.5")); }

    @Test
    void coefficientMaximalAccepte() { NoteService.validerCoefficient(d("5")); }

    @Test
    void coefficientTropFaibleRefuse() {
        ResponseStatusException e = assertThrows(ErreurHttp.class, () -> NoteService.validerCoefficient(d("0.25")));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatusCode());
    }

    @Test
    void coefficientTropEleveRefuse() {
        assertThrows(ErreurHttp.class, () -> NoteService.validerCoefficient(d("5.5")));
    }

    @Test
    void coefficientNonMultipleRefuse() {
        assertThrows(ErreurHttp.class, () -> NoteService.validerCoefficient(d("1.1")));
    }

    // ---------- Periode ----------

    @Test
    void unePeriodeOuverteAutoriseLaSaisie() {
        Periode p = new Periode();
        p.ouverte = true;
        assertDoesNotThrow(() -> NoteService.exigerPeriodeOuverte(p));
    }

    @Test
    void unePeriodeFermeeRefuseLaSaisieAvec409() {
        Periode p = new Periode();
        p.ouverte = false;
        ResponseStatusException e = assertThrows(ErreurHttp.class, () -> NoteService.exigerPeriodeOuverte(p));
        assertEquals(HttpStatus.CONFLICT, e.getStatusCode());
        assertTrue(e.getReason().contains("Periode close"));
    }
}
