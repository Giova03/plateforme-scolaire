package fr.scolaria.entite;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

/** Deliberation d'une classe pour une periode : simulation ou validation par la direction. */
@Entity
@Table(name = "deliberations")
public class Deliberation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "classe_id", nullable = false)
    public Long classeId;

    @Column(name = "periode_id", nullable = false)
    public Long periodeId;

    @Column(nullable = false, length = 10)
    public String statut = "SIMULE";

    @Column(name = "seuil_admission", nullable = false, precision = 3, scale = 2)
    public BigDecimal seuilAdmission = new BigDecimal("10.00");

    @Column(name = "seuil_redoublement", nullable = false, precision = 3, scale = 2)
    public BigDecimal seuilRedoublement = new BigDecimal("8.00");

    @Column(name = "seuil_exclusion", nullable = false, precision = 3, scale = 2)
    public BigDecimal seuilExclusion = new BigDecimal("6.00");

    @Column(name = "validee_par")
    public Long valideePar;

    @Column(name = "validee_le")
    public Instant valideeLe;

    @Column(name = "cree_le", nullable = false)
    public Instant creeLe = Instant.now();

    public static final String SIMULE = "SIMULE";
    public static final String VALIDE = "VALIDE";
}
