package fr.scolaria.service;

import fr.scolaria.depot.AuditLogRepository;
import fr.scolaria.entite.AuditLog;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

/** Journalisation d'audit des actions sensibles. */
@Service
public class AuditLogService {

    private final AuditLogRepository depot;

    public AuditLogService(AuditLogRepository depot) {
        this.depot = depot;
    }

    public void journaliser(Long utilisateurId, String action, String cible, String details, HttpServletRequest requete) {
        AuditLog ligne = new AuditLog();
        ligne.utilisateurId = utilisateurId;
        ligne.action = action;
        ligne.cible = tronquer(cible, 120);
        ligne.details = tronquer(details, 400);
        ligne.ip = requete == null ? null : tronquer(ipClient(requete), 45);
        depot.save(ligne);
    }

    public static String ipClient(HttpServletRequest requete) {
        if (requete == null) {
            return "inconnu";
        }
        String xff = requete.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        return requete.getRemoteAddr();
    }

    private static String tronquer(String valeur, int taille) {
        if (valeur == null) {
            return null;
        }
        return valeur.length() <= taille ? valeur : valeur.substring(0, taille);
    }
}
