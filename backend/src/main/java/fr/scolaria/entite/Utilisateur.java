package fr.scolaria.entite;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "utilisateurs")
public class Utilisateur {
    public static final String ADMIN = "ADMIN";
    public static final String PROFESSEUR = "PROFESSEUR";
    public static final String PARENT = "PARENT";
    public static final String ELEVE = "ELEVE";

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false, length = 190)
    public String email;

    @Column(name = "mot_de_passe", nullable = false, length = 120)
    public String motDePasse;

    @Column(nullable = false, length = 80)
    public String nom;

    @Column(nullable = false, length = 80)
    public String prenom;

    @Column(nullable = false, length = 20)
    public String role;

    @Column(nullable = false)
    public boolean actif = true;

    @Column(name = "cree_le", nullable = false)
    public Instant creeLe = Instant.now();

    @Column(name = "dernier_acces")
    public Instant dernierAcces;
}
