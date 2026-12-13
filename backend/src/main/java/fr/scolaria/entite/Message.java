package fr.scolaria.entite;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "messages")
public class Message {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "expediteur_id", nullable = false)
    public Long expediteurId;

    @Column(name = "destinataire_id", nullable = false)
    public Long destinataireId;

    @Column(name = "fil_uuid", nullable = false)
    public UUID filUuid;

    @Column(name = "reponse_a")
    public Long reponseAId;

    @Column(nullable = false, length = 150)
    public String objet;

    @Column(nullable = false, columnDefinition = "text")
    public String contenu;

    @Column(nullable = false)
    public boolean lu = false;

    @Column(name = "lu_le")
    public Instant luLe;

    @Column(name = "cree_le", nullable = false)
    public Instant creeLe = Instant.now();
}
