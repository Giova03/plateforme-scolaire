import { describe, expect, it } from 'vitest';
import { grouperResultats, navigationPour, requeteCherchable } from './recherche';
import type { ResultatRecherche } from './recherche';

const eleve: ResultatRecherche = { type: 'ELEVE', id: 101, titre: 'Leo Colin', sousTitre: 'Eleve — 6e A' };
const classe: ResultatRecherche = { type: 'CLASSE', id: 1, titre: '6e A', sousTitre: '6e — 2025-2026' };
const note: ResultatRecherche = { type: 'NOTE', id: 50, titre: 'Controle n3', sousTitre: 'note du 2025-10-02' };
const paiement: ResultatRecherche = { type: 'PAIEMENT', id: 7, titre: 'PAY-2026-00007', sousTitre: 'MOBILE_MONEY' };

describe('navigationPour', () => {
  it('route chaque type vers la bonne page', () => {
    expect(navigationPour(eleve)).toBe('/eleves');
    expect(navigationPour(classe)).toBe('/classes');
    expect(navigationPour(note)).toBe('/notes');
    expect(navigationPour(paiement)).toBe('/tableau-de-bord');
    expect(navigationPour({ type: 'PROFESSEUR', id: 2, titre: 'x', sousTitre: null })).toBe('/utilisateurs');
    expect(navigationPour({ type: 'PARENT', id: 3, titre: 'x', sousTitre: null })).toBe('/utilisateurs');
  });
});

describe('grouperResultats', () => {
  it('regroupe par type en conservant l ordre d arrivee', () => {
    const groupes = grouperResultats([eleve, classe, note, paiement, { ...eleve, id: 102 }]);
    expect(groupes.map(g => g.type)).toEqual(['ELEVE', 'CLASSE', 'NOTE', 'PAIEMENT']);
    expect(groupes[0].resultats.length).toBe(2);
    expect(groupes[0].libelle).toBe('Élèves');
    expect(groupes[1].libelle).toBe('Classes');
  });
  it('retourne un groupe vide pour aucune donnee', () => {
    expect(grouperResultats([])).toEqual([]);
  });
});

describe('requeteCherchable', () => {
  it('exige au moins 2 caracteres significatifs', () => {
    expect(requeteCherchable('leo')).toBe(true);
    expect(requeteCherchable('  leo  ')).toBe(true);
    expect(requeteCherchable('a')).toBe(false);
    expect(requeteCherchable('   ')).toBe(false);
    expect(requeteCherchable('')).toBe(false);
  });
});
