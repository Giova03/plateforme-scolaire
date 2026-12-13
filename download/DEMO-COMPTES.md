# Scolaria — comptes de demonstration

Mot de passe commun a tous les comptes : `Demo!Scolaria2026`
(stocke en BCrypt cout 12 — ne jamais utiliser en production).

## Direction

| Role    | Nom             | E-mail                         | Notes                       |
| ------- | --------------- | ------------------------------ | --------------------------- |
| ADMIN   | Claire Fontaine | claire.fontaine@scolaria.fr    | Direction, tous les droits  |

## Professeurs (9)

| Nom               | E-mail                          | Matiere principale      |
| ----------------- | ------------------------------- | ----------------------- |
| Sophie Marchand   | sophie.marchand@scolaria.fr     | Mathématiques (6e→3e)   |
| Julien Perrin     | julien.perrin@scolaria.fr       | Français (toutes)       |
| Amélie Rousseau   | amelie.rousseau@scolaria.fr     | Histoire-Géographie     |
| Thomas Lefèvre    | thomas.lefevre@scolaria.fr      | SVT                     |
| Nathalie Girard   | nathalie.girard@scolaria.fr     | Physique-Chimie (4e+)   |
| Pierre Moreau     | pierre.moreau@scolaria.fr       | Anglais                 |
| Isabelle Laurent  | isabelle.laurent@scolaria.fr    | EPS                     |
| David Benoît      | david.benoit@scolaria.fr        | Technologie             |
| Sylvie Dupont     | sylvie.dupont@scolaria.fr       | Mathématiques (2nde+)   |

Chaque professeur est principal d'une classe (6e A pour S. Marchand, etc.).

## Parents (6)

| Nom              | E-mail                     | Enfants (extraits)                     |
| ---------------- | -------------------------- | -------------------------------------- |
| Marceline Aubert | marceline.aubert@scolaria.fr | Léo Durand (6e A) et un autre enfant |
| Karim Haddad     | karim.haddad@scolaria.fr   | Emma Martin (4e A) et un autre enfant  |
| Lydia Petit      | lydia.petit@scolaria.fr    | Nathan Bernard (Tle A) et un autre     |
| Olivier Renard   | olivier.renard@scolaria.fr | un enfant                              |
| Fabien Colin     | fabien.colin@scolaria.fr   | deux enfants                           |
| Sandra Vidal     | sandra.vidal@scolaria.fr   | deux enfants                           |

## Eleves avec compte de connexion (3)

| Nom            | E-mail                          | Classe |
| -------------- | ------------------------------- | ------ |
| Léo Durand     | leo.durand@eleve.scolaria.fr    | 6e A   |
| Emma Martin    | emma.martin@eleve.scolaria.fr   | 4e A   |
| Nathan Bernard | nathan.bernard@eleve.scolaria.fr | Tle A |

Les 219 autres eleves existent dans le referentiel (fiches, notes) mais n'ont pas
de compte de connexion — modele habituel : l'acces de l'eleve passe par sa famille
ou un compte ouvre plus tard.

## Donnees chargees (FLYWAY_LOCATIONS incluant classpath:db/demo)

- 9 classes (6e A → Tle A), 8 matieres, 222 eleves, 60 enseignements.
- 2250 notes du 1er trimestre (periode fermee — lecture seule).
- 2e trimestre OUVERT : la saisie de notes est autorisee.
- 60 creneaux d'emploi du temps (lundi-vendredi, 08:00-17:30).
- 5 messages sur 3 fils de discussion (direction↔prof, prof↔parent, parent↔direction).

## Pour tester les parcours

1. **Parent** (Marceline Aubert) : consulter le bulletin de Léo, lire le message
   de M. Perrin, repondre dans le fil.
2. **Professeur** (Julien Perrin) : saisir une note du 2e trimestre ; verifier qu'une
   valeur `15,3` est refusee (pas de 0,25) et que le 1er trimestre est clos (409).
3. **Eleve** (Léo Durand) : consulter ses notes ; la messagerie est bloquee (403).
4. **ADMIN** (Claire Fontaine) : utilisateurs, toutes les classes, emploi du temps
   par classe (le parametre classeId est requis).
