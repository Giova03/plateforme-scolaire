package fr.scolaria.service;

import fr.scolaria.api.ApiDtos;
import fr.scolaria.depot.EnseignementRepository;
import fr.scolaria.depot.EleveRepository;
import fr.scolaria.depot.MessageRepository;
import fr.scolaria.depot.ParentRepository;
import fr.scolaria.depot.ProfesseurRepository;
import fr.scolaria.depot.UtilisateurRepository;
import fr.scolaria.entite.Message;
import fr.scolaria.entite.Utilisateur;
import fr.scolaria.erreur.ErreurHttp;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Messagerie interne : matrice de destinataires par role, fils de discussion, suivi de lecture. */
@Service
public class MessageService {

    private final MessageRepository messages;
    private final UtilisateurRepository utilisateurs;
    private final ParentRepository parents;
    private final EleveRepository eleves;
    private final ProfesseurRepository professeurs;
    private final EnseignementRepository enseignements;
    private final PerimetreAccesService perimetre;
    private final AuditLogService audit;

    public MessageService(MessageRepository messages, UtilisateurRepository utilisateurs,
                          ParentRepository parents, EleveRepository eleves, ProfesseurRepository professeurs,
                          EnseignementRepository enseignements, PerimetreAccesService perimetre,
                          AuditLogService audit) {
        this.messages = messages;
        this.utilisateurs = utilisateurs;
        this.parents = parents;
        this.eleves = eleves;
        this.professeurs = professeurs;
        this.enseignements = enseignements;
        this.perimetre = perimetre;
        this.audit = audit;
    }

    // ---------- Boites ----------

    @Transactional(readOnly = true)
    public ApiDtos.PageReponse<ApiDtos.MessageVue> boite(Utilisateur courant, String boite, int page, int taille) {
        exigerRoleAutorise(courant);
        boolean envoyes = "envoyes".equals(boite);
        Page<Message> resultat = envoyes
                ? messages.findByExpediteurId(courant.id, PageRequest.of(page, taille))
                : messages.findByDestinataireId(courant.id, PageRequest.of(page, taille));
        return new ApiDtos.PageReponse<>(resultat.getContent().stream().map(this::vue).toList(),
                resultat.getNumber(), resultat.getSize(), resultat.getTotalElements(), resultat.getTotalPages());
    }

    public long nonLus(Utilisateur courant) {
        exigerRoleAutorise(courant);
        return messages.countByDestinataireIdAndLuFalse(courant.id);
    }

    // ---------- Envoi ----------

    @Transactional
    public ApiDtos.MessageVue envoyer(Utilisateur courant, ApiDtos.MessageRequete requete, HttpServletRequest http) {
        exigerRoleAutorise(courant);
        // (a) Validation objet + contenu AVANT toute verification de destinataire
        if (requete.objet() == null || requete.objet().isBlank()) {
            throw new ErreurHttp(HttpStatus.BAD_REQUEST, "L objet du message est requis.");
        }
        if (requete.objet().length() > 150) {
            throw new ErreurHttp(HttpStatus.BAD_REQUEST, "L objet du message ne doit pas depasser 150 caracteres.");
        }
        if (requete.contenu() == null || requete.contenu().isBlank()) {
            throw new ErreurHttp(HttpStatus.BAD_REQUEST, "Le contenu du message est requis.");
        }
        if (requete.contenu().length() > 5000) {
            throw new ErreurHttp(HttpStatus.BAD_REQUEST, "Le contenu du message ne doit pas depasser 5000 caracteres.");
        }
        // (b) Destinataire existant
        Utilisateur dest = utilisateurs.findById(requete.destinataireId())
                .orElseThrow(() -> new ErreurHttp(HttpStatus.NOT_FOUND, PerimetreAccesService.INTROUVABLE));
        // (c) Matrice des roles
        if (!destinataireAutorise(courant, dest)) {
            throw new ErreurHttp(HttpStatus.BAD_REQUEST, "Destinataire non autorise.");
        }
        // (d) Fil de discussion
        UUID fil;
        if (requete.reponseAId() != null) {
            Message reference = messages.findById(requete.reponseAId())
                    .orElseThrow(() -> new ErreurHttp(HttpStatus.NOT_FOUND, PerimetreAccesService.INTROUVABLE));
            if (!courant.id.equals(reference.expediteurId) && !courant.id.equals(reference.destinataireId)) {
                throw new ErreurHttp(HttpStatus.NOT_FOUND, PerimetreAccesService.INTROUVABLE);
            }
            fil = reference.filUuid;
            // Reponse : le destinataire doit deja participer au fil (aucun ajout de tiers a une conversation existante).
            if (messages.countParticipant(fil, dest.id) == 0) {
                throw new ErreurHttp(HttpStatus.NOT_FOUND, PerimetreAccesService.INTROUVABLE);
            }
        } else {
            fil = UUID.randomUUID();
        }
        Message m = new Message();
        m.expediteurId = courant.id;
        m.destinataireId = dest.id;
        m.filUuid = fil;
        m.reponseAId = requete.reponseAId();
        m.objet = requete.objet().trim();
        m.contenu = requete.contenu();
        m = messages.save(m);
        audit.journaliser(courant.id, "message_envoye", dest.email, null, http);
        return vue(m);
    }

    private void exigerRoleAutorise(Utilisateur courant) {
        if (Utilisateur.ELEVE.equals(courant.role)) {
            throw new ErreurHttp(HttpStatus.FORBIDDEN, "Accès refuse.");
        }
    }

    /** Matrice : ADMIN -> tous ; PROFESSEUR -> admin, collegues, parents de ses eleves ; PARENT -> admin, professeurs de ses enfants. */
    boolean destinataireAutorise(Utilisateur expediteur, Utilisateur dest) {
        if (expediteur.id.equals(dest.id)) {
            return false;
        }
        switch (expediteur.role) {
            case Utilisateur.ADMIN -> {
                return true;
            }
            case Utilisateur.PROFESSEUR -> {
                if (Utilisateur.ADMIN.equals(dest.role) || Utilisateur.PROFESSEUR.equals(dest.role)) {
                    return true;
                }
                if (Utilisateur.PARENT.equals(dest.role)) {
                    var prof = perimetre.professeurDe(expediteur.id);
                    var parent = perimetre.parentDe(dest.id);
                    if (prof == null || parent == null) {
                        return false;
                    }
                    Set<Long> classesProf = new HashSet<>(perimetre.classeIdsDuProfesseur(prof.id));
                    return perimetre.classeIdsDuParent(parent.id).stream().anyMatch(classesProf::contains);
                }
                return false;
            }
            case Utilisateur.PARENT -> {
                if (Utilisateur.ADMIN.equals(dest.role)) {
                    return true;
                }
                if (Utilisateur.PROFESSEUR.equals(dest.role)) {
                    var prof = perimetre.professeurDe(dest.id);
                    var parent = perimetre.parentDe(expediteur.id);
                    if (prof == null || parent == null) {
                        return false;
                    }
                    Set<Long> classesProf = new HashSet<>(perimetre.classeIdsDuProfesseur(prof.id));
                    return perimetre.classeIdsDuParent(parent.id).stream().anyMatch(classesProf::contains);
                }
                return false;
            }
            default -> {
                return false;
            }
        }
    }

    // ---------- Fils et lecture ----------

    @Transactional(readOnly = true)
    public ApiDtos.FilVue fil(Utilisateur courant, UUID filUuid) {
        exigerRoleAutorise(courant);
        if (messages.countParticipant(filUuid, courant.id) == 0) {
            throw new ErreurHttp(HttpStatus.NOT_FOUND, PerimetreAccesService.INTROUVABLE);
        }
        List<ApiDtos.MessageVue> liste = messages.findByFilUuidOrderByCreeLeAsc(filUuid).stream()
                .map(this::vue).toList();
        String sujet = liste.isEmpty() ? null : liste.get(0).objet();
        return new ApiDtos.FilVue(filUuid, sujet, liste);
    }

    @Transactional(readOnly = true)
    public ApiDtos.MessageVue detail(Utilisateur courant, Long id) {
        exigerRoleAutorise(courant);
        Message m = messageOu404(id);
        if (!courant.id.equals(m.expediteurId) && !courant.id.equals(m.destinataireId)) {
            throw new ErreurHttp(HttpStatus.NOT_FOUND, PerimetreAccesService.INTROUVABLE);
        }
        return vue(m);
    }

    @Transactional
    public void marquerLu(Utilisateur courant, Long id) {
        exigerRoleAutorise(courant);
        Message m = messageOu404(id);
        if (!courant.id.equals(m.destinataireId)) {
            throw new ErreurHttp(HttpStatus.NOT_FOUND, PerimetreAccesService.INTROUVABLE);
        }
        if (!m.lu) {
            m.lu = true;
            m.luLe = Instant.now();
            messages.save(m);
        }
    }

    // ---------- Destinataires possibles ----------

    @Transactional(readOnly = true)
    public List<ApiDtos.DestinataireVue> destinataires(Utilisateur courant) {
        exigerRoleAutorise(courant);
        List<Utilisateur> resultat = new ArrayList<>();
        switch (courant.role) {
            case Utilisateur.ADMIN -> utilisateurs.findAll().stream()
                    .filter(u -> u.actif && !u.id.equals(courant.id)).forEach(resultat::add);
            case Utilisateur.PROFESSEUR -> {
                var prof = perimetre.professeurDe(courant.id);
                Set<Long> classesProf = prof == null ? Set.of()
                        : new HashSet<>(perimetre.classeIdsDuProfesseur(prof.id));
                // admin + collegues professeurs
                utilisateurs.findAll().stream()
                        .filter(u -> u.actif && !u.id.equals(courant.id)
                                && (Utilisateur.ADMIN.equals(u.role) || Utilisateur.PROFESSEUR.equals(u.role)))
                        .forEach(resultat::add);
                // parents d'eleves de ses enseignements
                if (!classesProf.isEmpty()) {
                    Set<Long> elevesClasses = eleves.findByClasseIdIn(List.copyOf(classesProf)).stream()
                            .map(e -> e.id).collect(java.util.stream.Collectors.toSet());
                    parents.findAll().forEach(parent -> {
                        if (eleves.enfantsDeParent(parent.id).stream().anyMatch(e -> elevesClasses.contains(e.id))) {
                            utilisateurs.findById(parent.utilisateurId)
                                    .filter(u -> u.actif)
                                    .ifPresent(resultat::add);
                        }
                    });
                }
            }
            case Utilisateur.PARENT -> {
                var parent = perimetre.parentDe(courant.id);
                List<Long> classesParent = parent == null ? List.of() : perimetre.classeIdsDuParent(parent.id);
                // admin
                utilisateurs.findAll().stream()
                        .filter(u -> u.actif && Utilisateur.ADMIN.equals(u.role)).forEach(resultat::add);
                // professeurs de ses enfants
                if (!classesParent.isEmpty()) {
                    Set<Long> profsIds = enseignements.findByClasseIdIn(classesParent).stream()
                            .map(e -> e.professeurId).collect(java.util.stream.Collectors.toSet());
                    professeurs.findAllById(profsIds).forEach(p ->
                            utilisateurs.findById(p.utilisateurId).filter(u -> u.actif).ifPresent(resultat::add));
                }
            }
            default -> { }
        }
        return resultat.stream()
                .sorted(java.util.Comparator.comparing((Utilisateur u) -> u.nom).thenComparing(u -> u.prenom))
                .distinct()
                .map(u -> new ApiDtos.DestinataireVue(u.id, u.nom, u.prenom, u.role))
                .toList();
    }

    // ---------- Internes ----------

    private Message messageOu404(Long id) {
        return messages.findById(id)
                .orElseThrow(() -> new ErreurHttp(HttpStatus.NOT_FOUND, PerimetreAccesService.INTROUVABLE));
    }

    private ApiDtos.MessageVue vue(Message m) {
        var expediteur = utilisateurs.findById(m.expediteurId).orElse(null);
        var destinataire = utilisateurs.findById(m.destinataireId).orElse(null);
        return new ApiDtos.MessageVue(m.id, m.filUuid, m.objet, m.contenu,
                expediteur == null ? null : new ApiDtos.PersonneRole(expediteur.id, expediteur.nom, expediteur.prenom, expediteur.role),
                destinataire == null ? null : new ApiDtos.PersonneRole(destinataire.id, destinataire.nom, destinataire.prenom, destinataire.role),
                m.lu, m.creeLe, m.reponseAId);
    }
}
