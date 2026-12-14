package fr.scolaria.entite;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "resultats_deliberation")
public class ResultatDeliberation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "deliberation_id", nullable = false)
    public Long deliberationId;

    @Column(name = "eleve_id", nullable = false)
    public Long eleveId;

    @Column(nullable = false, precision = 4, scale = 2)
    public BigDecimal moyenne;

    @Column(nullable = false)
    public int rang;

    @Column(name = "credits_obtenus", nullable = false)
    public int creditsObtenus;

    @Column(name = "credits_total", nullable = false)
    public int creditsTotal;

    @Column(nullable = false, length = 20)
    public String mention;

    @Column(nullable = false, length = 20)
    public String decision;

    @Column(length = 400)
    public String observation;

    @Column(name = "conseil_ia", length = 400)
    public String conseilIa;

    public static final String ADMIS = "ADIS";
    public static final String REDOUBLANT = "REDOUBLANT";
    public static final String AJOURNE = "AJOURNE";
    public static final String EXCLU = "EXCLU";
}
