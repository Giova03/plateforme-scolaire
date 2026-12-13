package fr.scolaria.entite;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "classes")
public class Classe {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false, length = 40, unique = true)
    public String libelle;

    @Column(nullable = false, length = 20)
    public String niveau;

    @Column(name = "annee_scolaire", nullable = false, length = 9)
    public String anneeScolaire;

    @Column(name = "professeur_principal_id")
    public Long professeurPrincipalId;
}
