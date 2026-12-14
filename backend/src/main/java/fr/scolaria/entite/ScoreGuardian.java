package fr.scolaria.entite;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** Instantane des scores Guardian AI d'un eleve pour une periode (historise pour les tendances). */
@Entity
@Table(name = "scores_guardian")
public class ScoreGuardian {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "eleve_id", nullable = false)
    public Long eleveId;

    @Column(name = "periode_id", nullable = false)
    public Long periodeId;

    @Column(nullable = false)
    public int risque;

    @Column(nullable = false)
    public int engagement;

    @Column(nullable = false)
    public int progression;

    @Column(name = "calcule_le", nullable = false)
    public Instant calculeLe = Instant.now();
}
