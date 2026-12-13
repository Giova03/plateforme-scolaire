package fr.scolaria.service;

import fr.scolaria.api.ApiDtos;
import fr.scolaria.depot.MatiereRepository;
import fr.scolaria.depot.PeriodeRepository;
import fr.scolaria.entite.Matiere;
import fr.scolaria.entite.Periode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

/** Referentiel : matieres et periodes (lecture). */
@Service
public class ReferentielService {

    private final MatiereRepository matieres;
    private final PeriodeRepository periodes;

    public ReferentielService(MatiereRepository matieres, PeriodeRepository periodes) {
        this.matieres = matieres;
        this.periodes = periodes;
    }

    @Transactional(readOnly = true)
    public List<ApiDtos.MatiereVue> matieres() {
        return matieres.findAllByOrderByLibelleAsc().stream()
                .map(m -> new ApiDtos.MatiereVue(m.id, m.libelle, m.code)).toList();
    }

    @Transactional(readOnly = true)
    public List<ApiDtos.PeriodeVue> periodes() {
        return periodes.findAllByOrderByIdAsc().stream()
                .map(p -> new ApiDtos.PeriodeVue(p.id, p.libelle, p.anneeScolaire, p.dateDebut, p.dateFin, p.ouverte))
                .toList();
    }

    public Matiere matiereOu404(Long id) {
        return matieres.findById(id).orElseThrow(() ->
                new fr.scolaria.erreur.ErreurHttp(org.springframework.http.HttpStatus.NOT_FOUND,
                        PerimetreAccesService.INTROUVABLE));
    }

    public Periode periodeOu404(Long id) {
        return periodes.findById(id).orElseThrow(() ->
                new fr.scolaria.erreur.ErreurHttp(org.springframework.http.HttpStatus.NOT_FOUND,
                        PerimetreAccesService.INTROUVABLE));
    }
}
