package fr.scolaria.entite;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "refresh_tokens")
public class RefreshToken {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "utilisateur_id", nullable = false)
    public Long utilisateurId;

    @Column(name = "jeton_hash", nullable = false, length = 64)
    public String jetonHash;

    @Column(nullable = false)
    public UUID famille;

    @Column(name = "expire_le", nullable = false)
    public Instant expireLe;

    @Column(name = "cree_le", nullable = false)
    public Instant creeLe = Instant.now();

    @Column(nullable = false)
    public boolean revoque = false;

    @Column(name = "revoque_le")
    public Instant revoqueLe;
}
