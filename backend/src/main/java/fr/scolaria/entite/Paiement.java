package fr.scolaria.entite;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "paiements")
public class Paiement {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "frais_id", nullable = false)
    public Long fraisId;

    @Column(nullable = false, precision = 10, scale = 2)
    public BigDecimal montant;

    @Column(nullable = false, length = 20)
    public String moyen;

    @Column(length = 60)
    public String reference;

    @Column(name = "paye_le", nullable = false)
    public Instant payeLe = Instant.now();

    @Column(name = "enregistre_par")
    public Long enregistrePar;
}
