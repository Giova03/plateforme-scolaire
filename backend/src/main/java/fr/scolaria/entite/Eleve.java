package fr.scolaria.entite;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "eleves")
public class Eleve {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "utilisateur_id", unique = true)
    public Long utilisateurId;

    @Column(name = "classe_id", nullable = false)
    public Long classeId;

    @Column(nullable = false, length = 80)
    public String prenom;

    @Column(nullable = false, length = 80)
    public String nom;

    @Column(name = "date_naissance")
    public LocalDate dateNaissance;

    @Column(length = 1)
    public String sexe;
}
