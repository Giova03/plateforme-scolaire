package fr.scolaria.entite;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "frais_scolarite")
public class FraisScolarite {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "eleve_id", nullable = false)
    public Long eleveId;

    @Column(nullable = false, length = 120)
    public String libelle;

    @Column(nullable = false, precision = 10, scale = 2)
    public BigDecimal montant;

    @Column(nullable = false, length = 3)
    public String monnaie = "EUR";

    @Column(nullable = false)
    public LocalDate echeance;

    @Column(nullable = false, length = 20)
    public String statut = "EN_ATTENTE";

    @Column(name = "cree_le", nullable = false)
    public Instant creeLe = Instant.now();

    public static final String EN_ATTENTE = "EN_ATTENTE";
    public static final String PARTIEL = "PARTIEL";
    public static final String PAYE = "PAYE";
    public static final String ANNULE = "ANNULE";
}
