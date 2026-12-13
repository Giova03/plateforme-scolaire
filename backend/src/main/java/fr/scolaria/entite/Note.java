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
@Table(name = "notes")
public class Note {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "eleve_id", nullable = false)
    public Long eleveId;

    @Column(name = "enseignement_id", nullable = false)
    public Long enseignementId;

    @Column(name = "periode_id", nullable = false)
    public Long periodeId;

    @Column(nullable = false, precision = 4, scale = 2)
    public BigDecimal valeur;

    @Column(nullable = false, precision = 3, scale = 2)
    public BigDecimal coefficient;

    @Column(nullable = false, length = 120)
    public String intitule;

    @Column(name = "date_note", nullable = false)
    public LocalDate dateNote;

    @Column(length = 500)
    public String commentaire;

    @Column(name = "cree_par")
    public Long creePar;

    @Column(name = "cree_le", nullable = false)
    public Instant creeLe = Instant.now();

    @Column(name = "modifie_le")
    public Instant modifieLe;
}
