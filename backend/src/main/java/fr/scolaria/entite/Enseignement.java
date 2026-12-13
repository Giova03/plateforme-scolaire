package fr.scolaria.entite;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "enseignements")
public class Enseignement {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "professeur_id", nullable = false)
    public Long professeurId;

    @Column(name = "matiere_id", nullable = false)
    public Long matiereId;

    @Column(name = "classe_id", nullable = false)
    public Long classeId;
}
