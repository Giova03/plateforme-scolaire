package fr.scolaria.service;

import org.springframework.stereotype.Service;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Limitation des tentatives de connexion : 10 echecs par 5 minutes (cle email + IP), en memoire. */
@Service
public class RateLimiterService {

    public static final int MAX_ECHECS = 10;
    public static final Duration FENETRE = Duration.ofMinutes(5);

    private final Map<String, Deque<Instant>> echecs = new ConcurrentHashMap<>();

    /** @return true si la cle est bloquee. */
    public synchronized boolean bloque(String cle) {
        purger(cle);
        Deque<Instant> file = echecs.get(cle);
        return file != null && file.size() >= MAX_ECHECS;
    }

    /** Nombre de secondes restantes avant deverrouillage (pour Retry-After). */
    public synchronized long secondesRestantes(String cle) {
        purger(cle);
        Deque<Instant> file = echecs.get(cle);
        if (file == null || file.isEmpty()) {
            return 0;
        }
        Instant plusAncien = file.peekFirst();
        long restant = FENETRE.toSeconds() - Duration.between(plusAncien, Instant.now()).getSeconds();
        return Math.max(1, restant);
    }

    public synchronized void echec(String cle) {
        purger(cle);
        echecs.computeIfAbsent(cle, k -> new ArrayDeque<>()).addLast(Instant.now());
    }

    public synchronized void succes(String cle) {
        echecs.remove(cle);
    }

    private void purger(String cle) {
        Deque<Instant> file = echecs.get(cle);
        if (file == null) {
            return;
        }
        Instant limite = Instant.now().minus(FENETRE);
        while (!file.isEmpty() && file.peekFirst().isBefore(limite)) {
            file.pollFirst();
        }
        if (file.isEmpty()) {
            echecs.remove(cle);
        }
    }
}
