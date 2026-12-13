package fr.scolaria.service;

import fr.scolaria.api.ApiDtos;
import fr.scolaria.depot.EnseignementRepository;
import fr.scolaria.depot.EleveRepository;
import fr.scolaria.depot.MessageRepository;
import fr.scolaria.depot.ParentRepository;
import fr.scolaria.depot.ProfesseurRepository;
import fr.scolaria.depot.UtilisateurRepository;
import fr.scolaria.entite.Message;
import fr.scolaria.entite.Professeur;
import fr.scolaria.entite.Parent;
import fr.scolaria.entite.Utilisateur;
import fr.scolaria.erreur.ErreurHttp;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Matrice de messagerie, fils de discussion et suivi de lecture. */
class MessageServiceTest {

    private MessageRepository messages;
    private UtilisateurRepository utilisateurs;
    private ParentRepository parents;
    private EleveRepository eleves;
    private ProfesseurRepository professeurs;
    private EnseignementRepository enseignements;
    private PerimetreAccesService perimetre;
    private AuditLogService audit;
    private MessageService service;

    private Utilisateur admin;
    private Utilisateur prof;
    private Utilisateur parent;
    private Utilisateur autreParent;
    private Utilisateur eleveCompte;

    @BeforeEach
    void installer() {
        messages = Mockito.mock(MessageRepository.class);
        utilisateurs = Mockito.mock(UtilisateurRepository.class);
        parents = Mockito.mock(ParentRepository.class);
        eleves = Mockito.mock(EleveRepository.class);
        professeurs = Mockito.mock(ProfesseurRepository.class);
        enseignements = Mockito.mock(EnseignementRepository.class);
        perimetre = Mockito.mock(PerimetreAccesService.class);
        audit = Mockito.mock(AuditLogService.class);
        service = new MessageService(messages, utilisateurs, parents, eleves, professeurs,
                enseignements, perimetre, audit);

        admin = utilisateur(1, "ADMIN");
        prof = utilisateur(3, "PROFESSEUR");
        parent = utilisateur(11, "PARENT");
        autreParent = utilisateur(12, "PARENT");
        eleveCompte = utilisateur(17, "ELEVE");
    }

    private static Utilisateur utilisateur(int id, String role) {
        Utilisateur u = new Utilisateur();
        u.id = (long) id;
        u.nom = "Nom" + id;
        u.prenom = "Prenom" + id;
        u.role = role;
        u.actif = true;
        return u;
    }

    /** Autorise parent (11) -> prof (3) dans la matrice (les deux ont un lien avec la classe 2). */
    private void autoriserParentVersProf() {
        Professeur ligneProf = new Professeur();
        ligneProf.id = 3L;
        Parent ligneParent = new Parent();
        ligneParent.id = 5L;
        when(perimetre.professeurDe(prof.id)).thenReturn(ligneProf);
        when(perimetre.parentDe(parent.id)).thenReturn(ligneParent);
        when(perimetre.classeIdsDuProfesseur(3L)).thenReturn(List.of(2L));
        when(perimetre.classeIdsDuParent(5L)).thenReturn(List.of(2L));
    }

    // ---------- Matrice des destinataires ----------

    @Test
    void adminPeutEcrireATous() {
        assertTrue(service.destinataireAutorise(admin, prof));
        assertTrue(service.destinataireAutorise(admin, parent));
    }

    @Test
    void personneNeSecritLuiMeme() {
        assertFalse(service.destinataireAutorise(admin, admin));
    }

    @Test
    void profEcritAuxColleguesEtAdmin() {
        assertTrue(service.destinataireAutorise(prof, admin));
        assertTrue(service.destinataireAutorise(prof, utilisateur(4, "PROFESSEUR")));
    }

    @Test
    void profEcritAuParentDeSonEleve() {
        Professeur p = new Professeur();
        p.id = 1L;
        Parent pa = new Parent();
        pa.id = 5L;
        when(perimetre.professeurDe(prof.id)).thenReturn(p);
        when(perimetre.parentDe(parent.id)).thenReturn(pa);
        when(perimetre.classeIdsDuProfesseur(1L)).thenReturn(List.of(1L, 2L));
        when(perimetre.classeIdsDuParent(5L)).thenReturn(List.of(2L));
        assertTrue(service.destinataireAutorise(prof, parent));
    }

    @Test
    void profNecritPasAuParentDElevesEtrangers() {
        Professeur p = new Professeur();
        p.id = 1L;
        Parent pa = new Parent();
        pa.id = 5L;
        when(perimetre.professeurDe(prof.id)).thenReturn(p);
        when(perimetre.parentDe(autreParent.id)).thenReturn(pa);
        when(perimetre.classeIdsDuProfesseur(1L)).thenReturn(List.of(1L));
        when(perimetre.classeIdsDuParent(5L)).thenReturn(List.of(9L));
        assertFalse(service.destinataireAutorise(prof, autreParent));
    }

    @Test
    void parentEcritAuxProfesseursDeSesEnfants() {
        Professeur p = new Professeur();
        p.id = 3L;
        Parent pa = new Parent();
        pa.id = 5L;
        when(perimetre.professeurDe(prof.id)).thenReturn(p);
        when(perimetre.parentDe(parent.id)).thenReturn(pa);
        when(perimetre.classeIdsDuProfesseur(3L)).thenReturn(List.of(2L));
        when(perimetre.classeIdsDuParent(5L)).thenReturn(List.of(2L, 3L));
        assertTrue(service.destinataireAutorise(parent, prof));
    }

    @Test
    void parentNecritPasAuxProfesseursDEtrangers() {
        Professeur p = new Professeur();
        p.id = 8L;
        Parent pa = new Parent();
        pa.id = 5L;
        when(perimetre.professeurDe(prof.id)).thenReturn(p);
        when(perimetre.parentDe(parent.id)).thenReturn(pa);
        when(perimetre.classeIdsDuProfesseur(8L)).thenReturn(List.of(7L));
        when(perimetre.classeIdsDuParent(5L)).thenReturn(List.of(2L));
        assertFalse(service.destinataireAutorise(parent, prof));
    }

    @Test
    void parentNecritPasAUnAutreParent() {
        assertFalse(service.destinataireAutorise(parent, autreParent));
    }

    @Test
    void unEleveNEstJamaisAutorise() {
        assertFalse(service.destinataireAutorise(eleveCompte, admin));
    }

    @Test
    void unEleveEstRefuseAvec403() {
        ResponseStatusException e = assertThrows(ErreurHttp.class,
                () -> service.boite(eleveCompte, "recus", 0, 20));
        assertEquals(HttpStatus.FORBIDDEN, e.getStatusCode());
    }

    // ---------- Envoi ----------

    private ApiDtos.MessageRequete requete(Long dest, String objet, Long reponseA) {
        return new ApiDtos.MessageRequete(dest, objet, "Bonjour, un echange au sujet des resultats.", reponseA);
    }

    @Test
    void objetVideEstRefuseAvantTout() {
        ResponseStatusException e = assertThrows(ErreurHttp.class,
                () -> service.envoyer(admin, requete(999L, "", null), null));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatusCode());
        verifyNoInteractions(utilisateurs);
    }

    @Test
    void destinataireInexistantDonne404() {
        when(utilisateurs.findById(999L)).thenReturn(Optional.empty());
        ResponseStatusException e = assertThrows(ErreurHttp.class,
                () -> service.envoyer(admin, requete(999L, "Objet valide", null), null));
        assertEquals(HttpStatus.NOT_FOUND, e.getStatusCode());
    }

    @Test
    void envoiDansUneNouvelleDiscussionCreeUnFil() {
        autoriserParentVersProf();
        when(utilisateurs.findById(prof.id)).thenReturn(Optional.of(prof));
        when(messages.save(any())).thenAnswer(inv -> inv.getArgument(0));
        ApiDtos.MessageVue vue = service.envoyer(parent, requete(prof.id, "Demande d entretien", null), null);
        assertNotNull(vue.filUuid());
        assertEquals("Demande d entretien", vue.objet());
        verify(messages).save(any());
    }

    @Test
    void uneReponseHeriteDuFilEtPeutRepondre() {
        autoriserParentVersProf();
        UUID fil = UUID.randomUUID();
        Message reference = new Message();
        reference.id = 99L;
        reference.expediteurId = prof.id;
        reference.destinataireId = parent.id;
        reference.filUuid = fil;
        reference.objet = "Suivi";
        when(messages.findById(99L)).thenReturn(Optional.of(reference));
        when(utilisateurs.findById(prof.id)).thenReturn(Optional.of(prof));
        when(messages.countParticipant(fil, prof.id)).thenReturn(1L);
        when(messages.save(any())).thenAnswer(inv -> inv.getArgument(0));
        ApiDtos.MessageVue vue = service.envoyer(parent, requete(prof.id, "RE : Suivi", 99L), null);
        assertEquals(fil, vue.filUuid());
    }

    @Test
    void repondreAvecUnTiersHorsFilDonne404() {
        // Une reponse ne peut pas introduire un nouveau participant dans un fil existant (fuite de conversation).
        autoriserParentVersProf();
        UUID fil = UUID.randomUUID();
        Message reference = new Message();
        reference.id = 99L;
        reference.expediteurId = prof.id;
        reference.destinataireId = parent.id;
        reference.filUuid = fil;
        reference.objet = "Suivi";
        when(messages.findById(99L)).thenReturn(Optional.of(reference));
        when(utilisateurs.findById(prof.id)).thenReturn(Optional.of(prof));
        when(messages.countParticipant(fil, prof.id)).thenReturn(0L);
        ResponseStatusException e = assertThrows(ErreurHttp.class,
                () -> service.envoyer(parent, requete(prof.id, "RE", 99L), null));
        assertEquals(HttpStatus.NOT_FOUND, e.getStatusCode());
    }

    @Test
    void repondreAUnMessageDAutruiDonne404() {
        autoriserParentVersProf();
        Message reference = new Message();
        reference.id = 99L;
        reference.expediteurId = 42L;
        reference.destinataireId = 43L;
        reference.filUuid = UUID.randomUUID();
        when(messages.findById(99L)).thenReturn(Optional.of(reference));
        when(utilisateurs.findById(prof.id)).thenReturn(Optional.of(prof));
        ResponseStatusException e = assertThrows(ErreurHttp.class,
                () -> service.envoyer(parent, requete(prof.id, "RE", 99L), null));
        assertEquals(HttpStatus.NOT_FOUND, e.getStatusCode());
    }

    // ---------- Fils et lecture ----------

    @Test
    void unNonParticipantNAccedePasAuFil() {
        UUID fil = UUID.randomUUID();
        when(messages.countParticipant(fil, parent.id)).thenReturn(0L);
        ResponseStatusException e = assertThrows(ErreurHttp.class, () -> service.fil(parent, fil));
        assertEquals(HttpStatus.NOT_FOUND, e.getStatusCode());
    }

    @Test
    void leFilRestitueLesMessagesDansLOrdre() {
        UUID fil = UUID.randomUUID();
        Message m1 = new Message();
        m1.id = 1L;
        m1.expediteurId = parent.id;
        m1.destinataireId = prof.id;
        m1.filUuid = fil;
        m1.objet = "Sujet initial";
        m1.contenu = "Bonjour";
        when(messages.countParticipant(fil, parent.id)).thenReturn(1L);
        when(messages.findByFilUuidOrderByCreeLeAsc(fil)).thenReturn(List.of(m1));
        when(utilisateurs.findById(parent.id)).thenReturn(Optional.of(parent));
        when(utilisateurs.findById(prof.id)).thenReturn(Optional.of(prof));
        ApiDtos.FilVue f = service.fil(parent, fil);
        assertEquals("Sujet initial", f.sujet());
        assertEquals(1, f.messages().size());
    }

    @Test
    void marquerLuEstReserveAuDestinataire() {
        Message m = new Message();
        m.id = 7L;
        m.expediteurId = parent.id;
        m.destinataireId = prof.id;
        when(messages.findById(7L)).thenReturn(Optional.of(m));
        ResponseStatusException e = assertThrows(ErreurHttp.class, () -> service.marquerLu(parent, 7L));
        assertEquals(HttpStatus.NOT_FOUND, e.getStatusCode());
        service.marquerLu(prof, 7L);
        assertTrue(m.lu);
        verify(messages).save(m);
    }
}
