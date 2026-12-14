/** Recherche globale CTRL+K : logique pure testable (navigation et groupement des resultats). */

export interface ResultatRecherche {
  type: 'ELEVE' | 'CLASSE' | 'PROFESSEUR' | 'PARENT' | 'NOTE' | 'PAIEMENT';
  id: number;
  titre: string;
  sousTitre: string | null;
}

export interface ResultatGroupe {
  type: ResultatRecherche['type'];
  libelle: string;
  resultats: ResultatRecherche[];
}

/** Libelles francais affiches dans l'interface de recherche. */
export const LIBELLES_TYPES: Record<ResultatRecherche['type'], string> = {
  ELEVE: 'Élèves',
  CLASSE: 'Classes',
  PROFESSEUR: 'Professeurs',
  PARENT: 'Parents',
  NOTE: 'Notes',
  PAIEMENT: 'Paiements',
};

/** Destination de navigation selon le type de resultat retourne par /api/recherche. */
export function navigationPour(r: ResultatRecherche): string {
  switch (r.type) {
    case 'ELEVE': return '/eleves';
    case 'CLASSE': return '/classes';
    case 'PROFESSEUR':
    case 'PARENT': return '/utilisateurs';
    case 'NOTE': return '/notes';
    case 'PAIEMENT': return '/tableau-de-bord';
    default: return '/tableau-de-bord';
  }
}

/** Groupe les resultats par type en conservant l'ordre d'arrivee (pour l'affichage par sections). */
export function grouperResultats(resultats: ResultatRecherche[]): ResultatGroupe[] {
  const groupes: ResultatGroupe[] = [];
  const parType = new Map<ResultatRecherche['type'], ResultatGroupe>();
  for (const r of resultats) {
    let groupe = parType.get(r.type);
    if (!groupe) {
      groupe = { type: r.type, libelle: LIBELLES_TYPES[r.type] ?? r.type, resultats: [] };
      parType.set(r.type, groupe);
      groupes.push(groupe);
    }
    groupe.resultats.push(r);
  }
  return groupes;
}

/** Une requete est cherchable a partir de 2 caracteres (apres nettoyage). */
export function requeteCherchable(q: string): boolean {
  return q.trim().length >= 2;
}
