package fr.scolaria.entite;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalTime;

@Entity
@Table(name = "emploi_du_temps")
public class CreneauEdt {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "classe_id", nullable = false)
    public Long classeId;

    @Column(name = "matiere_id", nullable = false)
    public Long matiereId;

    @Column(name = "professeur_id", nullable = false)
    public Long professeurId;

    @Column(nullable = false)
    public Short jour;

    @Column(name = "heure_debut", nullable = false)
    public LocalTime heureDebut;

    @Column(name = "heure_fin", nullable = false)
    public LocalTime heureFin;

    @Column(length = 20)
    public String salle;
}
