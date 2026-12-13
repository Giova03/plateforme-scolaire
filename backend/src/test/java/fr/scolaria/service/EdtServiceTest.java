package fr.scolaria.service;

import fr.scolaria.api.ApiDtos;
import fr.scolaria.depot.ClasseRepository;
import fr.scolaria.depot.CreneauEdtRepository;
import fr.scolaria.depot.EleveRepository;
import fr.scolaria.depot.EnseignementRepository;
import fr.scolaria.depot.MatiereRepository;
import fr.scolaria.depot.ProfesseurRepository;
import fr.scolaria.depot.UtilisateurRepository;
import fr.scolaria.entite.*;
import fr.scolaria.erreur.ErreurHttp;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

/** Portee de l'emploi du temps selon le role. */
class EdtServiceTest {

    private CreneauEdtRepository creneaux;
    private EleveRepository eleves;
    private PerimetreAccesService perimetre;
    private ClasseRepository classes;
    private EdtService service;

    private Utilisateur admin;
    private Utilisateur prof;
    private Utilisateur parent;
    private Utilisateur eleveCompte;

    @BeforeEach
    void installer() {
        creneaux = Mockito.mock(CreneauEdtRepository.class);
        MatiereRepository matieres = Mockito.mock(MatiereRepository.class);
        ProfesseurRepository professeurs = Mockito.mock(ProfesseurRepository.class);
        UtilisateurRepository utilisateurs = Mockito.mock(UtilisateurRepository.class);
        classes = Mockito.mock(ClasseRepository.class);
        eleves = Mockito.mock(EleveRepository.class);
        EnseignementRepository enseignements = Mockito.mock(EnseignementRepository.class);
        perimetre = Mockito.mock(PerimetreAccesService.class);
        service = new EdtService(creneaux, matieres, professeurs, utilisateurs, classes, eleves,
                enseignements, perimetre);

        admin = compte(1, "ADMIN");
        prof = compte(3, "PROFESSEUR");
        parent = compte(11, "PARENT");
        eleveCompte = compte(17, "ELEVE");

        Matiere math = new Matiere();
        math.id = 1L;
        math.libelle = "Mathématiques";
        when(matieres.findById(1L)).thenReturn(Optional.of(math));
        Classe c1 = new Classe();
        c1.id = 1L;
        c1.libelle = "6e A";
        when(classes.findById(1L)).thenReturn(Optional.of(c1));
        Professeur pRow = new Professeur();
        pRow.id = 1L;
        pRow.utilisateurId = 2L;
        when(professeurs.findById(1L)).thenReturn(Optional.of(pRow));
        Utilisateur uProf = compte(2, "PROFESSEUR");
        when(utilisateurs.findById(2L)).thenReturn(Optional.of(uProf));
    }

    private static Utilisateur compte(int id, String role) {
        Utilisateur u = new Utilisateur();
        u.id = (long) id;
        u.nom = "Nom" + id;
        u.prenom = "Prenom" + id;
        u.role = role;
        u.actif = true;
        return u;
    }

    private static CreneauEdt creneau(long id, long classe, int jour, String debut) {
        CreneauEdt c = new CreneauEdt();
        c.id = id;
        c.classeId = classe;
        c.matiereId = 1L;
        c.professeurId = 1L;
        c.jour = (short) jour;
        c.heureDebut = LocalTime.parse(debut);
        c.heureFin = LocalTime.parse("09:00");
        c.salle = "B101";
        return c;
    }

    @Test
    void unEleveVoitSaClasse() {
        Eleve moi = new Eleve();
        moi.id = 1L;
        moi.classeId = 1L;
        when(eleves.findByUtilisateurId(17L)).thenReturn(Optional.of(moi));
        when(creneaux.findByClasseIdOrderByJourAscHeureDebutAsc(1L))
                .thenReturn(List.of(creneau(1, 1, 1, "08:00"), creneau(6, 1, 1, "09:00")));
        List<ApiDtos.CreneauVue> vues = service.creneaux(eleveCompte, null);
        assertEquals(2, vues.size());
        assertEquals("08:00", vues.get(0).heureDebut());
        assertEquals("6e A", vues.get(0).classe().libelle());
    }

    @Test
    void unEleveSansFicheEstRefuse() {
        when(eleves.findByUtilisateurId(17L)).thenReturn(Optional.empty());
        ResponseStatusException e = assertThrows(ErreurHttp.class, () -> service.creneaux(eleveCompte, null));
        assertEquals(HttpStatus.NOT_FOUND, e.getStatusCode());
    }

    @Test
    void unParentSansEnfantEstRefuse() {
        when(perimetre.parentDe(11L)).thenReturn(null);
        ResponseStatusException e = assertThrows(ErreurHttp.class, () -> service.creneaux(parent, null));
        assertEquals(HttpStatus.NOT_FOUND, e.getStatusCode());
    }

    @Test
    void unParentVoitLesClassesDeSesEnfants() {
        Parent pa = new Parent();
        pa.id = 5L;
        when(perimetre.parentDe(11L)).thenReturn(pa);
        when(perimetre.classeIdsDuParent(5L)).thenReturn(List.of(1L, 4L));
        when(creneaux.findByClasseIdInOrderByJourAscHeureDebutAsc(List.of(1L, 4L)))
                .thenReturn(List.of(creneau(1, 1, 1, "08:00")));
        List<ApiDtos.CreneauVue> vues = service.creneaux(parent, null);
        assertEquals(1, vues.size());
    }

    @Test
    void unProfesseurVoitSesPropresCours() {
        Professeur pRow = new Professeur();
        pRow.id = 1L;
        when(perimetre.professeurDe(3L)).thenReturn(pRow);
        when(creneaux.findByProfesseurIdOrderByJourAscHeureDebutAsc(1L))
                .thenReturn(List.of(creneau(1, 1, 2, "10:30")));
        List<ApiDtos.CreneauVue> vues = service.creneaux(prof, null);
        assertEquals(1, vues.size());
    }

    @Test
    void unAdminDoitChoisirUneClasse() {
        ResponseStatusException e = assertThrows(ErreurHttp.class, () -> service.creneaux(admin, null));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatusCode());
        assertTrue(e.getReason().contains("classeId"));
    }

    @Test
    void unAdminAvecUneClasseInconnueEstRefuse() {
        when(classes.findById(99L)).thenReturn(Optional.empty());
        ResponseStatusException e = assertThrows(ErreurHttp.class, () -> service.creneaux(admin, 99L));
        assertEquals(HttpStatus.NOT_FOUND, e.getStatusCode());
    }

    @Test
    void lAdminObtientLEmploiDuTempsDeLaClasse() {
        when(creneaux.findByClasseIdOrderByJourAscHeureDebutAsc(1L))
                .thenReturn(List.of(creneau(1, 1, 1, "08:00")));
        List<ApiDtos.CreneauVue> vues = service.creneaux(admin, 1L);
        assertEquals(1, vues.size());
        assertEquals("Mathématiques", vues.get(0).matiere().libelle());
    }
}
