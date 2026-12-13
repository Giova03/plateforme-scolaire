package fr.scolaria.entite;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "audit_log")
public class AuditLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "utilisateur_id")
    public Long utilisateurId;

    @Column(nullable = false, length = 60)
    public String action;

    @Column(length = 120)
    public String cible;

    @Column(length = 400)
    public String details;

    @Column(length = 45)
    public String ip;

    @Column(name = "cree_le", nullable = false)
    public Instant creeLe = Instant.now();
}
