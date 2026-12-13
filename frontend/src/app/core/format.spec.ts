import { describe, expect, it } from 'vitest';
import {
  moyenneFr, dateFr, dateCourteFr, heureFr, JOURS, LIBELLES_ROLES,
  couleurMatiere, motDePasseValide, noteValide, coefficientValide,
} from './format';

describe('moyenneFr', () => {
  it('affiche la moyenne avec une virgule francaise', () => {
    expect(moyenneFr(11.5)).toBe('11,50');
    expect(moyenneFr(12)).toBe('12,00');
    expect(moyenneFr(19.25)).toBe('19,25');
  });
  it('affiche un tiret pour une valeur absente', () => {
    expect(moyenneFr(null)).toBe('—');
    expect(moyenneFr(undefined)).toBe('—');
  });
});

describe('dates', () => {
  it('formate une date ISO en francais', () => {
    expect(dateFr('2025-09-01')).toContain('2025');
    expect(dateCourteFr('2025-09-01')).toMatch(/01\/09\/2025/);
  });
  it('tolere une valeur absente ou invalide', () => {
    expect(dateFr(null)).toBe('—');
    expect(dateFr('bogus')).toBe('—');
    expect(heureFr(undefined)).toBe('—');
  });
});

describe('motDePasseValide', () => {
  it('accepte un mot de passe conforme', () => {
    expect(motDePasseValide('Demo!Scolaria2026')).toBe(true);
    expect(motDePasseValide('NouveauMotDePasse123')).toBe(true);
  });
  it('refuse les mots de passe faibles', () => {
    expect(motDePasseValide('court1')).toBe(false);
    expect(motDePasseValide('uniquementdeslettres')).toBe(false);
    expect(motDePasseValide('123456789012')).toBe(false);
    expect(motDePasseValide('')).toBe(false);
  });
});

describe('noteValide / coefficientValide', () => {
  it('accepte les multiples de 0,25 dans les bornes', () => {
    expect(noteValide(0)).toBe(true);
    expect(noteValide(20)).toBe(true);
    expect(noteValide(15.25)).toBe(true);
    expect(noteValide(15.3)).toBe(false);
    expect(noteValide(-1)).toBe(false);
    expect(noteValide(20.5)).toBe(false);
  });
  it('valide les coefficients entre 0,5 et 5', () => {
    expect(coefficientValide(0.5)).toBe(true);
    expect(coefficientValide(5)).toBe(true);
    expect(coefficientValide(2.25)).toBe(true);
    expect(coefficientValide(0.25)).toBe(false);
    expect(coefficientValide(5.5)).toBe(false);
    expect(coefficientValide(1.1)).toBe(false);
  });
});

describe('referentiel UI', () => {
  it('expose les cinq jours ouvrables', () => {
    expect(JOURS).toEqual(['Lundi', 'Mardi', 'Mercredi', 'Jeudi', 'Vendredi']);
  });
  it('traduit les roles en francais', () => {
    expect(LIBELLES_ROLES['ADMIN']).toBe('Administration');
    expect(LIBELLES_ROLES['PARENT']).toBe('Parent');
  });
  it('attribue une couleur stable par matiere', () => {
    expect(couleurMatiere(1)).toBe(couleurMatiere(1));
    expect(couleurMatiere(9)).toBe(couleurMatiere(1));
    expect(couleurMatiere(null)).toBeTruthy();
  });
});
