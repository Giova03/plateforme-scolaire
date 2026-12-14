package fr.scolaria.entite;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "absences")
public class Absence {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "eleve_id", nullable = false)
    public Long eleveId;

    @Column(name = "date_abs", nullable = false)
    public LocalDate dateAbs;

    @Column(name = "demi_journee", nullable = false)
    public int demiJournee = 1;

    @Column(nullable = false)
    public boolean justifiee = false;

    @Column(length = 300)
    public String motif;

    @Column(name = "cree_par")
    public Long creePar;

    @Column(name = "cree_le", nullable = false)
    public Instant creeLe = Instant.now();
}
