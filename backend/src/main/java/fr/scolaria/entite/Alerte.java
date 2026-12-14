package fr.scolaria.entite;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "alertes")
public class Alerte {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "eleve_id", nullable = false)
    public Long eleveId;

    @Column(name = "periode_id", nullable = false)
    public Long periodeId;

    @Column(nullable = false, length = 30)
    public String type;

    @Column(nullable = false, length = 10)
    public String gravite;

    @Column(nullable = false)
    public int score;

    @Column(length = 600)
    public String details;

    @Column(nullable = false, length = 12)
    public String statut = "OUVERTE";

    @Column(name = "cree_le", nullable = false)
    public Instant creeLe = Instant.now();

    public static final String BAISSE_RESULTATS = "BAISSE_RESULTATS";
    public static final String ABSENCES = "ABSENCES";
    public static final String DECROCHAGE = "DECROCHAGE";
    public static final String ECHEC = "ECHEC";
    public static final String COMPORTEMENT = "COMPORTEMENT";
}
