-- Scolaria v3 — donnees de demonstration pour les fondations (vie scolaire, finance, badges, annonces)
-- Deterministe : setseed garantit un jeu identique a chaque regeneration.

SELECT setseed(0.42196);

-- ============ Absences : 3 par eleve, 6 (dont 5 non justifiees) pour un eleve sur quatre ============
INSERT INTO absences (eleve_id, date_abs, demi_journee, justifiee, motif, cree_par)
SELECT e.id,
       (SELECT date_debut FROM periodes WHERE ouverte) + floor(random() * 60)::int,
       1 + floor(random() * 2)::int,
       CASE WHEN e.id % 4 = 0 THEN (g = 1) ELSE random() < 0.42 END,
       CASE WHEN random() < 0.42 THEN 'Certificat medical'
            WHEN random() < 0.60 THEN 'Raison familiale'
            ELSE NULL END,
       1
FROM eleves e
CROSS JOIN generate_series(1, CASE WHEN e.id % 4 = 0 THEN 6 ELSE 3 END) g;

-- ============ Retards : une chance sur deux par eleve ============
INSERT INTO retards (eleve_id, date_ret, minutes, motif)
SELECT e.id,
       (SELECT date_debut FROM periodes WHERE ouverte) + floor(random() * 60)::int,
       5 + floor(random() * 25)::int,
       'Transport'
FROM eleves e CROSS JOIN generate_series(1, 1) g
WHERE random() < 0.5;

-- ============ Discipline : 1 evenement par eleve (majorite d'encouragements) ============
INSERT INTO evenements_discipline (eleve_id, type, categorie, description, date_evt, cree_par)
SELECT e.id,
       CASE WHEN random() < 0.38 THEN 'RECOMPENSE'
            WHEN random() < 0.68 THEN 'OBSERVATION'
            WHEN random() < 0.88 THEN 'ENCOURAGEMENT'
            ELSE 'SANCTION' END,
       CASE WHEN random() < 0.30 THEN 'Travail'
            WHEN random() < 0.55 THEN 'Comportement'
            WHEN random() < 0.75 THEN 'Assiduite'
            ELSE 'Vie de la classe' END,
       CASE WHEN random() < 0.33 THEN 'Participation remarquee en classe'
            WHEN random() < 0.66 THEN 'Progres constate sur la periode'
            ELSE 'Point de vigilance transmis a la famille' END,
       (SELECT date_debut FROM periodes WHERE ouverte) + floor(random() * 50)::int,
       1
FROM eleves e;

-- ============ Cahier de texte : une seance par enseignement ============
INSERT INTO cahier_texte (enseignement_id, periode_id, date_seance, contenu, devoirs)
SELECT en.id, (SELECT id FROM periodes WHERE ouverte),
       (SELECT date_debut FROM periodes WHERE ouverte) + ((en.id % 40) + 1)::int,
       'Sequence demarree : notions principales presentees, exercices d application en classe.',
       'Exercices 3 et 4 du chapitre en cours a terminer pour la prochaine seance.'
FROM enseignements en;

-- ============ Frais de scolarite : une echeance par eleve (periode ouverte) ============
INSERT INTO frais_scolarite (eleve_id, libelle, montant, monnaie, echeance, statut)
SELECT e.id,
       'Frais de scolarite — periode en cours',
       250.00,
       'EUR',
       (SELECT date_fin FROM periodes WHERE ouverte),
       CASE WHEN random() < 0.62 THEN 'PAYE'
            WHEN random() < 0.87 THEN 'PARTIEL'
            ELSE 'EN_ATTENTE' END
FROM eleves e;

-- ============ Paiements : solde complet si PAYE, 50 % si PARTIEL ============
INSERT INTO paiements (frais_id, montant, moyen, reference, enregistre_par)
SELECT f.id,
       CASE WHEN f.statut = 'PAYE' THEN f.montant ELSE round(f.montant / 2, 2) END,
       CASE WHEN random() < 0.35 THEN 'MOBILE_MONEY'
            WHEN random() < 0.75 THEN 'VIREMENT'
            ELSE 'ESPECES' END,
       'PAY-2026-' || lpad(f.id::text, 5, '0'),
       1
FROM frais_scolarite f
WHERE f.statut IN ('PAYE', 'PARTIEL');

-- ============ Badges et attributions ============
INSERT INTO badges (code, libelle, description, icone) VALUES
('ASSIDUITE', 'Assiduite exemplaire', 'Aucune absence non justifiee sur la periode', 'medaille'),
('EXCELLENCE', 'Excellence academique', 'Moyenne generale superieure ou egale a 16', 'etoile'),
('PROGRES', 'Prix du progres', 'Amelioration notable entre deux periodes', 'fusée'),
('PARTICIPATION', 'Participation active', 'Contribution reconnue en classe', 'conversation'),
('DEVOIRS', 'Devoirs irreprochables', 'Tous les devoirs rendus dans les delais', 'documents'),
('ESPRIT_EQUIPE', 'Esprit d equipe', 'Aide aux camarades et vie de la classe', 'eleves');

INSERT INTO eleve_badges (eleve_id, badge_id)
SELECT e.id, b.id
FROM eleves e CROSS JOIN badges b
WHERE (e.id * 7 + b.id * 13) % 10 < 3;  -- ~30 % des couples eleve-badge

-- ============ Annonces de la direction ============
INSERT INTO annonces (auteur_id, titre, corps, cibles)
VALUES
(1, 'Conseil de classe du 2e trimestre',
 'Les conseils de classe se tiendront la derniere semaine de mars. Les professeurs sont invites a saisir toutes les appreciations avant le vendredi precedent. La deliberation sera lancee a l issue de chaque conseil.',
 'ADMIN,PROFESSEUR'),
(1, 'Periode ouverte : saisie des notes',
 'La periode de saisie des notes du 2e trimestre est ouverte. Merci de respecter l echeance du 15 mars pour permettre la preparation des bulletins.',
 'PROFESSEUR'),
(1, 'Bulletin et entretiens familiaux',
 'Les bulletins du trimestre seront disponibles dans l espace famille. Des entretiens individuels sont organises la semaine suivante : inscription via la messagerie.',
 'PARENT');
