# Scolaria — choix d'architecture

## 1. Arbitrages effectues par un examen contradictoire

Le cahier des charges impose de soumettre chaque choix structurant a deux
approches evaluees par un examen contradictoire, puis d'arbitrer avec les
criteres securite, maintenabilite, performance. Deux arbitrages majeurs :

### a) Gestion des perimetres d'acces (anti-IDOR)

- **Approche A — verification cote controleur** : chaque endpoint verifie lui-meme
  le perimetre. Rapide a ecrire, mais dispersé : une omission = une fuite.
- **Approche B — service centralise (retenu)** : `PerimetreAccesService` est le
  seul endroit qui decide qui voit quoi ; tout echec donne le MEME 404.
  Arbitrage : B (securite par uniformite, testable en un seul endroit).
  Le tableau du rapport de pentest montre l'homogeneite des reponses.

### b) Stockage des jetons de rafraichissement

- **Approche A — jeton en clair en base** : simple, mais une fuite SQL expose
  des sessions utilisables immediatement.
- **Approche B — SHA-256 + rotation + famille (retenu)** : un vol de base ne
  donne rien ; la reutilisation d'un jeton consomme revoque toute la famille
  (detection de vol). Arbitrage : B (securite), au prix d'une transaction
  `REQUIRES_NEW` documentee (la revocation doit survivre au 401 metier).

## 2. Stack et decisions

| Sujet | Decision | Justification |
| --- | --- | --- |
| Backend | Spring Boot 3.4 / Java 21 (impose) | LTS, ecosysteme securite mature |
| Persistance | JPA + Flyway, `ddl-auto=validate` | Schema versionne, derive impossible |
| Modele relationnel | Clefs etrangeres brutes (Long) sans associations JPA cote entites | Moins de couplage d'entites, jointures explicites dans les services, validation de schema fiable |
| Bulletins | `BigDecimal` + HALF_UP 2 decimales, jamais `double` | Notes en pas de 0,25 : exactitude monetaire des moyennes |
| Pagination | Page JDBC standard cote ADMIN ; decoupage en memoire cote perimetres restreints (< 250 eleves) | Simplicite ; volume demo sans surprise |
| Frontend | Angular 19.2 standalone + signals + Tailwind 3.4 (choix justifie vs Angular Material : design system propre « Indigo nuit », taille de bundle maitrisee) | Exigence forte de qualité UI, dark mode complet |
| Rafraichissement cote client | Interceptor single-flight (une seule requete de refresh partagee) | Evite l'orage de refresh a l'expiration simultanee |
| Erreurs | RFC 7807 en francais, 404 uniforme | Cache les informations d'existence |
| Livraison | docker-compose (Postgres alpine, API JRE alpine non-root, nginx alpine non-root + CSP) | Image minimale, `no-new-privileges`, arret gracieux |
| CI | GitHub Actions : tests API, tests + build frontend, construction des images | Garde-fou automatique, aucun secret requis |

## 3. Organisation du code

```
backend/  (fr.scolaria)
  entite/ 13 entites correspondant aux 14 tables (liaison parent_eleve par requetes natives)
  depot/  13 repositories Spring Data
  service/ 12 services metier (auth, notes, bulletin, edt, messages, perimetre, rate-limiter, audit)
  web/     10 controleurs REST
  securite/ config Spring Security, filtre JWT, entree/refus RFC 7807
  erreur/  gestionnaire global (advices)
frontend/ (Angular)
  core/    auth, interceptor, guards, formatters fr-FR, toasts
  pages/   13 pages (connexion, shell, tableau de bord par role, notes, bulletin, EDT, messagerie...)
```

## 4. Donnees de demonstration

Generateur deterministe (`scripts/seedgen/gen-seed.mjs`, graine 20261212) :
19 comptes, 222 eleves, 60 enseignements, 2250 notes T1 (periode fermee), T2
ouverte pour la saisie, 60 creneaux EDT, 5 messages / 3 fils. Rejouable sans
derive (PRNG mulberry32), hashes BCrypt cout 12.
