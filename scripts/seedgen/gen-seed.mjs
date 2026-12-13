// Scolaria — generateur de donnees de demonstration (V2__seed_demo.sql)
// Deterministe : mulberry32 seed 20261212. Re-executable sans variation.
// Repartir : cd /home/z/my-project/scripts/seedgen && npm i bcryptjs && node gen-seed.mjs
import { writeFileSync, mkdirSync } from 'node:fs';
import { dirname } from 'node:path';
import { fileURLToPath } from 'node:url';
import { createRequire } from 'node:module';

const require = createRequire(import.meta.url);
const bcrypt = require('bcryptjs');

const __dirname = dirname(fileURLToPath(import.meta.url));
const OUT = '/home/z/my-project/backend/src/main/resources/db/demo/V2__seed_demo.sql';

// ---------- PRNG deterministe ----------
function mulberry32(seed) {
  let a = seed >>> 0;
  return function () {
    a |= 0; a = (a + 0x6D2B79F5) | 0;
    let t = Math.imul(a ^ (a >>> 15), 1 | a);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}
const rng = mulberry32(20261212);
const ri = (n) => Math.floor(rng() * n);

// ---------- Utilitaires ----------
const sansAccents = (s) => s.normalize('NFD').replace(/[\u0300-\u036f]/g, '');
const q = (s) => "'" + String(s).replace(/'/g, "''") + "'";
const emailDe = (p, n, domaine) =>
  sansAccents(`${p}.${n}`.toLowerCase()).replace(/[^a-z.]/g, '') + '@' + domaine;
const BCRYPT = bcrypt.hashSync('Demo!Scolaria2026', 12);

// ---------- Referentiel ----------
const MATIERES_CODES = ['MATH', 'FRA', 'HGEO', 'SVT', 'PHCH', 'ANGL', 'EPS', 'TECH'];
const MATIERES_LIBELLES = [
  'Mathématiques', 'Français', 'Histoire-Géographie', 'Sciences de la Vie et de la Terre',
  'Physique-Chimie', 'Anglais', 'Éducation Physique et Sportive', 'Technologie',
];
const CLASSES = [
  ['6e A', '6e'], ['6e B', '6e'], ['5e A', '5e'], ['4e A', '4e'], ['3e A', '3e'],
  ['2nde A', '2nde'], ['1re A', '1re'], ['1re B', '1re'], ['Tle A', 'Tle'],
];
const ANNEE = '2025-2026';

// Professeurs : id p (1..9) -> utilisateur_id p+1 (2..10)
const PROFS = [
  ['Sophie', 'Marchand'], ['Julien', 'Perrin'], ['Amélie', 'Rousseau'],
  ['Thomas', 'Lefèvre'], ['Nathalie', 'Girard'], ['Pierre', 'Moreau'],
  ['Isabelle', 'Laurent'], ['David', 'Benoît'], ['Sylvie', 'Dupont'],
];
// Parents : id p (1..6) -> utilisateur_id 10+p (11..16)
const PARENTS = [
  ['Marceline', 'Aubert'], ['Karim', 'Haddad'], ['Lydia', 'Petit'],
  ['Olivier', 'Renard'], ['Fabien', 'Colin'], ['Sandra', 'Vidal'],
];

// Comptes eleves de demonstration : eleve id 1..3 <-> utilisateur_id 17..19
const ELEVES_COMPTES = [
  { prenom: 'Léo', nom: 'Durand', classe: 1 },
  { prenom: 'Emma', nom: 'Martin', classe: 4 },
  { prenom: 'Nathan', nom: 'Bernard', classe: 9 },
];

const PRENOMS = ['Alice','Lucas','Chloé','Hugo','Manon','Louis','Sarah','Gabriel','Inès','Raphaël',
  'Camille','Théo','Léa','Antoine','Jade','Maxime','Zoé','Paul','Louise','Arthur',
  'Eva','Nolan','Clara','Ethan','Anna','Noah','Julia','Tom','Marie','Yanis',
  'Alix','Rayan','Elise','Baptiste','Nina','Adam','Salomé','Enzo','Laura','Malo'];
const NOMS = ['Dubois','Bernot','Fontan','Chevalier','Rossi','Verne','Gallet','Perrin','Moreau','Girard',
  'André','Mercier','Blanc','Guérin','Boyer','Garnier','Chevalme','François','Legrand','Gauthier',
  'Perrault','Barbier','Collet','Vasseur','Leroy','Renaud','Marchand','Bonnet','Dupont','Lambert',
  'Bertrand','Rousseau','Fournier','Faure','Vincent','Moulin','Simon','Laurent','Michel','Clément'];

// ---------- Utilisateurs (19) ----------
const lignesUtilisateurs = [];
lignesUtilisateurs.push(`(1, ${q('claire.fontaine@scolaria.fr')}, ${q(BCRYPT)}, 'Fontaine', 'Claire', 'ADMIN', TRUE)`);
PROFS.forEach(([p, n], i) => {
  const uid = i + 2;
  lignesUtilisateurs.push(`(${uid}, ${q(emailDe(p, n, 'scolaria.fr'))}, ${q(BCRYPT)}, ${q(n)}, ${q(p)}, 'PROFESSEUR', TRUE)`);
});
PARENTS.forEach(([p, n], i) => {
  const uid = 11 + i;
  lignesUtilisateurs.push(`(${uid}, ${q(emailDe(p, n, 'scolaria.fr'))}, ${q(BCRYPT)}, ${q(n)}, ${q(p)}, 'PARENT', TRUE)`);
});
ELEVES_COMPTES.forEach((e, i) => {
  const uid = 17 + i;
  lignesUtilisateurs.push(`(${uid}, ${q(emailDe(e.prenom, e.nom, 'eleve.scolaria.fr'))}, ${q(BCRYPT)}, ${q(e.nom)}, ${q(e.prenom)}, 'ELEVE', TRUE)`);
});

// ---------- Eleves (222) ----------
const eleves = [];
for (let i = 1; i <= 222; i++) {
  const compte = ELEVES_COMPTES[i - 1];
  if (compte) {
    eleves.push({ id: i, classe: compte.classe, prenom: compte.prenom, nom: compte.nom, uid: 16 + i });
    continue;
  }
  let classe = ((i - 1) % 9) + 1;
  if (i === 2) classe = 4;
  if (i === 3) classe = 9;
  const prenom = PRENOMS[(i * 3) % PRENOMS.length];
  const nom = NOMS[(i * 7) % NOMS.length];
  eleves.push({ id: i, classe, prenom, nom, uid: null });
}

// ---------- Enseignements (60) : professeur_id = id de la table professeurs (1..9) ----------
const profParMatiere = { 2: 2, 3: 3, 4: 4, 5: 5, 6: 6, 7: 7, 8: 8 };
const enseignements = [];
let eid = 0;
for (let c = 1; c <= 9; c++) {
  const listeMat = [1, 2, 3, 6, 7, 4];
  if (c >= 4) listeMat.push(5);
  for (const m of listeMat) {
    eid++;
    const prof = m === 1 ? (c <= 3 ? 1 : 9) : profParMatiere[m];
    enseignements.push({ id: eid, prof, matiere: m, classe: c });
  }
}

// ---------- Liaisons parent-eleve (10) ----------
const liaisons = [
  [1, 1], [1, 24], [2, 2], [2, 48], [3, 3], [3, 72],
  [4, 96], [5, 120], [5, 121], [6, 144],
];

// ---------- Notes (2250 exactement, periode T1 id=1) ----------
const NOTES_CIBLE = 2250;
const parClasse = new Map();
for (const e of enseignements) {
  if (!parClasse.has(e.classe)) parClasse.set(e.classe, []);
  parClasse.get(e.classe).push(e);
}
const INTITULES = ['Devoir surveillé', 'Interrogation écrite', 'Devoir maison', 'Évaluation de fin de chapitre'];
const COMMENTAIRES = [
  'Des progrès nets, continuez ainsi.', 'Travail sérieux mais trop hâtif.',
  'Doit approfondir les révisions.', 'Excellente participation orale.',
  'Résultats irréguliers, de la constance est attendue.', null,
];
const COEFS = [0.5, 1, 1, 1, 1, 2, 2, 3];
const noteAleatoire = () => {
  let v = 12.5 + (rng() + rng() + rng() - 1.5) * 4.6;
  v = Math.max(2, Math.min(19.5, v));
  return Math.round(v * 4) / 4;
};
const dateNoteAleatoire = () => {
  const off = ri(91);
  const d = new Date(Date.UTC(2025, 8, 1) + off * 86400000);
  return d.toISOString().slice(0, 10);
};
const notes = [];
const compteurDs = new Map();
const pushNote = (eleve, ens) => {
  const cle = `${eleve}:${ens}`;
  const nb = (compteurDs.get(cle) || 0) + 1;
  compteurDs.set(cle, nb);
  const intitule = `${INTITULES[ri(INTITULES.length)]} n°${nb}`;
  notes.push({ eleve, ens, valeur: noteAleatoire(), coef: COEFS[ri(COEFS.length)],
    intitule, date: dateNoteAleatoire(), commentaire: COMMENTAIRES[ri(COMMENTAIRES.length)] });
};
for (const el of eleves) for (const ens of parClasse.get(el.classe)) pushNote(el.id, ens.id);
for (const el of eleves) {
  for (const ens of parClasse.get(el.classe)) {
    if (notes.length >= NOTES_CIBLE) break;
    if (rng() < 0.5) pushNote(el.id, ens.id);
  }
  if (notes.length >= NOTES_CIBLE) break;
}
let idxEleve = 0;
while (notes.length < NOTES_CIBLE && idxEleve < eleves.length * 50) {
  const el = eleves[idxEleve % eleves.length];
  const enss = parClasse.get(el.classe);
  const ens = enss[idxEleve % enss.length];
  if ((compteurDs.get(`${el.id}:${ens.id}`) || 0) < 2) pushNote(el.id, ens.id);
  idxEleve++;
}
if (notes.length !== NOTES_CIBLE) throw new Error(`Nombre de notes incorrect : ${notes.length}`);

// ---------- Emploi du temps (60 creneaux) ----------
const GRILLE = [
  ['08:00', '09:00'], ['09:00', '10:00'], ['10:30', '11:30'], ['11:30', '12:30'],
  ['14:00', '15:00'], ['15:00', '16:00'], ['16:30', '17:30'],
];
const edt = enseignements.map((e) => {
  const jour = ((e.id - 1) % 5) + 1;
  const [hd, hf] = GRILLE[Math.floor((e.id - 1) / 5) % 7];
  return { ...e, jour, hd, hf, salle: 'B' + (100 + e.id) };
});

// ---------- Messages (5, 3 fils) : ids utilisateurs directs ----------
const FIL_A = '11111111-1111-4111-8111-111111111111';
const FIL_B = '22222222-2222-4222-8222-222222222222';
const FIL_C = '33333333-3333-4333-8333-333333333333';
const messages = [
  { id: 1, exp: 1, dest: 2, fil: FIL_A, rep: null, objet: 'Réunion pédagogique de fin de trimestre',
    contenu: 'Bonjour Madame Marchand, la réunion pédagogique de fin de trimestre se tiendra le vendredi 12 décembre à 17 h en salle des professeurs. Merci de confirmer votre présence. Cordialement, Claire Fontaine, direction.', lu: false },
  { id: 2, exp: 2, dest: 1, fil: FIL_A, rep: 1, objet: 'RE : Réunion pédagogique de fin de trimestre',
    contenu: 'Bonjour Madame Fontaine, je confirme ma présence à la réunion du 12 décembre. Cordialement, Sophie Marchand.', lu: true },
  { id: 3, exp: 3, dest: 11, fil: FIL_B, rep: null, objet: 'Suivi de Léo en français',
    contenu: 'Bonjour Madame Aubert, je souhaiterais faire le point avec vous sur les résultats de Léo en français ce trimestre. Seriez-vous disponible pour un entretien la semaine prochaine ? Cordialement, Julien Perrin.', lu: false },
  { id: 4, exp: 11, dest: 3, fil: FIL_B, rep: 3, objet: 'RE : Suivi de Léo en français',
    contenu: 'Bonjour Monsieur Perrin, merci pour votre message. Je suis disponible jeudi en fin de journée ou vendredi matin. Cordialement, Marceline Aubert.', lu: true },
  { id: 5, exp: 15, dest: 1, fil: FIL_C, rep: null, objet: 'Demande de rendez-vous',
    contenu: 'Bonjour Madame Fontaine, je souhaiterais obtenir un rendez-vous avec le professeur principal de la classe de ma fille. Merci d avance pour votre retour. Cordialement, Fabien Colin.', lu: false },
];

// ---------- Generation SQL ----------
const S = [];
S.push('-- Scolaria — donnees de demonstration (V2)');
S.push('-- genere par scripts/seedgen/gen-seed.mjs (seed 20261212) — ne pas modifier a la main');
S.push('-- Comptes : mot de passe commun Demo!Scolaria2026 (bcrypt cout 12)');
S.push('BEGIN;');
S.push('');
S.push('-- Utilisateurs (19) : ids 1..19');
S.push("INSERT INTO utilisateurs (id, email, mot_de_passe, nom, prenom, role, actif) VALUES");
S.push(lignesUtilisateurs.join(',\n') + ';');
S.push('');
S.push('-- Professeurs (9) : prof.id = 1..9, utilisateur_id = 2..10');
S.push('INSERT INTO professeurs (id, utilisateur_id) VALUES');
S.push(PROFS.map((_, i) => `(${i + 1}, ${i + 2})`).join(', ') + ';');
S.push('');
S.push('-- Parents (6) : parent.id = 1..6, utilisateur_id = 11..16');
S.push('INSERT INTO parents (id, utilisateur_id) VALUES');
S.push(PARENTS.map((_, i) => `(${i + 1}, ${11 + i})`).join(', ') + ';');
S.push('');
S.push('-- Matieres (8)');
S.push('INSERT INTO matieres (id, libelle, code) VALUES');
S.push(MATIERES_CODES.map((c, i) => `(${i + 1}, ${q(MATIERES_LIBELLES[i])}, ${q(c)})`).join(', ') + ';');
S.push('');
S.push('-- Classes (9) : professeur_principal_id = prof.id (1..9)');
S.push('INSERT INTO classes (id, libelle, niveau, annee_scolaire, professeur_principal_id) VALUES');
S.push(CLASSES.map((c, i) => `(${i + 1}, ${q(c[0])}, ${q(c[1])}, ${q(ANNEE)}, ${i + 1})`).join(', ') + ';');
S.push('');
S.push('-- Eleves (222)');
S.push('INSERT INTO eleves (id, utilisateur_id, classe_id, prenom, nom, date_naissance, sexe) VALUES');
const niveauAnneeNaissance = { '6e': 2013, '5e': 2012, '4e': 2011, '3e': 2010, '2nde': 2009, '1re': 2008, 'Tle': 2007 };
S.push(eleves.map((e) => {
  const niveau = CLASSES[e.classe - 1][1];
  const an = niveauAnneeNaissance[niveau];
  const dna = `${an}-${String(1 + ri(12)).padStart(2, '0')}-${String(1 + ri(28)).padStart(2, '0')}`;
  const sexe = rng() < 0.5 ? 'F' : 'M';
  return `(${e.id}, ${e.uid ?? 'NULL'}, ${e.classe}, ${q(e.prenom)}, ${q(e.nom)}, ${q(dna)}, ${q(sexe)})`;
}).join(',\n') + ';');
S.push('');
S.push('-- Liaisons parent-eleve (10)');
S.push('INSERT INTO parent_eleve (parent_id, eleve_id) VALUES');
S.push(liaisons.map(([p, e]) => `(${p}, ${e})`).join(', ') + ';');
S.push('');
S.push('-- Enseignements (60) : professeur_id = prof.id 1..9');
S.push('INSERT INTO enseignements (id, professeur_id, matiere_id, classe_id) VALUES');
S.push(enseignements.map((e) => `(${e.id}, ${e.prof}, ${e.matiere}, ${e.classe})`).join(', ') + ';');
S.push('');
S.push('-- Periodes (T1 fermee, T2 ouverte)');
S.push("INSERT INTO periodes (id, libelle, annee_scolaire, date_debut, date_fin, ouverte) VALUES");
S.push(`(1, ${q('1er trimestre')}, ${q(ANNEE)}, '2025-09-01', '2025-11-30', FALSE),`);
S.push(`(2, ${q('2e trimestre')}, ${q(ANNEE)}, '2025-12-01', '2026-03-31', TRUE);`);
S.push('');
S.push(`-- Notes (${notes.length}, periode 1 uniquement) : cree_par = utilisateur du professeur (prof.id + 1)`);
S.push('INSERT INTO notes (id, eleve_id, enseignement_id, periode_id, valeur, coefficient, intitule, date_note, commentaire, cree_par) VALUES');
S.push(notes.map((n, i) => {
  const prof = enseignements[n.ens - 1].prof;
  const cm = n.commentaire ? `, ${q(n.commentaire)}` : ', NULL';
  return `(${i + 1}, ${n.eleve}, ${n.ens}, 1, ${n.valeur.toFixed(2)}, ${n.coef.toFixed(2)}, ${q(n.intitule)}, ${q(n.date)}${cm}, ${prof + 1})`;
}).join(',\n') + ';');
S.push('');
S.push('-- Emploi du temps (60 creneaux) : professeur_id = prof.id');
S.push('INSERT INTO emploi_du_temps (id, classe_id, matiere_id, professeur_id, jour, heure_debut, heure_fin, salle) VALUES');
S.push(edt.map((e) => `(${e.id}, ${e.classe}, ${e.matiere}, ${e.prof}, ${e.jour}, ${q(e.hd)}, ${q(e.hf)}, ${q(e.salle)})`).join(', ') + ';');
S.push('');
S.push('-- Messages (5, 3 fils) : expediteur/destinataire = utilisateurs.id');
S.push('INSERT INTO messages (id, expediteur_id, destinataire_id, fil_uuid, reponse_a, objet, contenu, lu) VALUES');
S.push(messages.map((m) =>
  `(${m.id}, ${m.exp}, ${m.dest}, ${q(m.fil)}, ${m.rep ?? 'NULL'}, ${q(m.objet)}, ${q(m.contenu)}, ${m.lu})`
).join(',\n') + ';');
S.push('');
for (const t of ['utilisateurs','professeurs','parents','matieres','classes','eleves','enseignements','periodes','notes','emploi_du_temps','messages']) {
  S.push(`SELECT setval(pg_get_serial_sequence('${t}', 'id'), (SELECT MAX(id) FROM ${t}));`);
}
S.push('');
S.push('COMMIT;');
S.push('');

mkdirSync(dirname(OUT), { recursive: true });
writeFileSync(OUT, S.join('\n'), 'utf8');

console.log('V2 genere :', OUT);
console.log('utilisateurs=19 professeurs=9 parents=6 matieres=8 classes=9 eleves=222 enseignements=60 notes=' + notes.length + ' edt=60 messages=5');
