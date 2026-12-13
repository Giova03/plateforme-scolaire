/** Formats FR : nombres a virgule et dates. */

const formatMoyenne = new Intl.NumberFormat('fr-FR', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
const formatDate = new Intl.DateTimeFormat('fr-FR', { day: 'numeric', month: 'long', year: 'numeric' });
const formatDateCourte = new Intl.DateTimeFormat('fr-FR', { day: '2-digit', month: '2-digit', year: 'numeric' });
const formatHeure = new Intl.DateTimeFormat('fr-FR', { hour: '2-digit', minute: '2-digit' });

export function moyenneFr(valeur: number | null | undefined): string {
  return valeur === null || valeur === undefined ? '—' : formatMoyenne.format(valeur);
}

export function dateFr(iso: string | null | undefined): string {
  if (!iso) {
    return '—';
  }
  const d = new Date(iso);
  return isNaN(d.getTime()) ? '—' : formatDate.format(d);
}

export function dateCourteFr(iso: string | null | undefined): string {
  if (!iso) {
    return '—';
  }
  const d = new Date(iso);
  return isNaN(d.getTime()) ? '—' : formatDateCourte.format(d);
}

export function heureFr(iso: string | null | undefined): string {
  if (!iso) {
    return '—';
  }
  const d = new Date(iso);
  return isNaN(d.getTime()) ? '—' : formatHeure.format(d);
}

export const JOURS = ['Lundi', 'Mardi', 'Mercredi', 'Jeudi', 'Vendredi'];

export const LIBELLES_ROLES: Record<string, string> = {
  ADMIN: 'Administration',
  PROFESSEUR: 'Professeur',
  PARENT: 'Parent',
  ELEVE: 'Élève',
};

export const COULEURS_MATIERES = [
  'bg-indigo-100 text-indigo-800 dark:bg-indigo-900/50 dark:text-indigo-200',
  'bg-emerald-100 text-emerald-800 dark:bg-emerald-900/50 dark:text-emerald-200',
  'bg-amber-100 text-amber-800 dark:bg-amber-900/50 dark:text-amber-200',
  'bg-sky-100 text-sky-800 dark:bg-sky-900/50 dark:text-sky-200',
  'bg-rose-100 text-rose-800 dark:bg-rose-900/50 dark:text-rose-200',
  'bg-violet-100 text-violet-800 dark:bg-violet-900/50 dark:text-violet-200',
  'bg-teal-100 text-teal-800 dark:bg-teal-900/50 dark:text-teal-200',
  'bg-orange-100 text-orange-800 dark:bg-orange-900/50 dark:text-orange-200',
];

export function couleurMatiere(id: number | null | undefined): string {
  if (id === null || id === undefined) {
    return COULEURS_MATIERES[0];
  }
  return COULEURS_MATIERES[id % COULEURS_MATIERES.length];
}

/** Valide un mot de passe : au moins 10 caracteres, une lettre et un chiffre. */
export function motDePasseValide(valeur: string): boolean {
  return valeur.length >= 10 && /[A-Za-z]/.test(valeur) && /[0-9]/.test(valeur);
}

/** Verifie qu'une valeur respecte le pas de 0,25 et ses bornes. */
export function noteValide(valeur: number): boolean {
  return valeur >= 0 && valeur <= 20 && Math.abs(valeur * 4 - Math.round(valeur * 4)) < 1e-9;
}

export function coefficientValide(coef: number): boolean {
  return coef >= 0.5 && coef <= 5 && Math.abs(coef * 4 - Math.round(coef * 4)) < 1e-9;
}
