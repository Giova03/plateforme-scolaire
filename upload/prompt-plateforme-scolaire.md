# Prompt optimisé — Plateforme de gestion d'établissements scolaires

*À coller tel quel dans une nouvelle conversation.*

---

Je veux une plateforme web complète de gestion d'établissements scolaires (élèves, classes, notes, emplois du temps, communication parents-professeurs, administration). Utilise le skill **secure-webdev** comme fil conducteur et suis ses 7 phases ; adapte sa stack par défaut aux contraintes ci-dessous, que je fixe explicitement.

## Stack imposée (contrainte utilisateur)
- **Backend : Java 21 + Spring Boot 3** (Spring Security, Spring Data JPA, PostgreSQL), avec **Maven Wrapper** (./mvnw) inclus pour que le projet compile sans installation globale.
- **Frontend : Angular 18+** (TypeScript strict, Angular Material ou Tailwind — choisis et justifie).
- **Monorepo à deux dossiers frères** : `backend/` et `frontend/`, jamais mélangés, connectés uniquement par une API REST documentée par un contrat OpenAPI que tu écris AVANT de coder les contrôleurs.

## Sécurité non négociable
- Aucune URL d'API, clé ou secret en dur dans le code : tout passe par des variables d'environnement (`.env` côté back, `environment.prod.ts` + fichier non committé côté front), avec `.env.example` documenté.
- **Swagger/springdoc désactivé en production** (profil `dev` uniquement) et actuator protégé par authentification.
- Auth JWT avec refresh, rôles (ADMIN, PROFESSEUR, PARENT, ELEVE), vérification d'autorisation côté serveur sur chaque endpoint — teste systématiquement qu'un parent ne peut pas lire les données d'un autre enfant (anti-IDOR).
- Validation double : Bean Validation côté Spring + validation réactive côté Angular.
- Rate limiting sur login et sur les endpoints publics ; CORS restreint à l'origine du frontend.
- Termine chaque phase de code par une **revue avec le skill security-reviewer** et corrige toutes ses findings avant de continuer.

## Organisation multi-agents
- Lance un **sous-agent backend et un sous-agent frontend en parallèle** sur des tâches indépendantes, et coordonne leurs interfaces via le contrat OpenAPI.
- Pour chaque choix d'architecture structurant (ex. gestion des notes, pagination, stratégie de cache), **propose 2 approches, fais-les évaluer par un agent juge indépendant sans lui dire laquelle est laquelle**, puis arbitre avec les critères : sécurité, maintenabilité, performance. Explique ton choix final.
- Travaille par phases avec un point d'état après chaque phase ; ne passe à la suivante qu'après validation de la précédente.

## Qualité frontend (exigence forte)
Le résultat ne doit PAS ressembler à une interface générée : construis un vrai design system (palette cohérente, typographie hiérarchisée, espacements réguliers, ombres subtiles), des micro-interactions soignées, un dark mode complet, et une version mobile propre. **Termine le frontend par un audit avec le skill web-design-guidelines** et corrige chaque finding. Montre-moi des captures via le navigateur avant de me livrer.

## Tests
- Unitaires (JUnit + Mockito côté back, Jasmine/Karma ou Vitest côté front) sur la logique métier.
- E2E sur les parcours critiques : connexion par rôle, saisie de notes, consultation parent.
- Un test obligatoire : accès non autorisé à une ressource protégée doit échouer.
- **Pentest** : avec le skill penetration-testing-with-strix sur l'app tournant en local uniquement — si Docker est disponible dans l'environnement, lance `strix -n -t http://localhost:8080 --scan-mode quick --max-budget 5` ; sinon exécute à la place un pentest manuel structuré (injection, IDOR, auth bypass, CORS, headers) et délivre le rapport de findings. Ne scanne JAMAIS une cible qui ne t'appartient pas.

## Livrables finaux
1. `backend/` et `frontend/` exécutables avec leurs README de démarrage.
2. `docker-compose.yml` (app + PostgreSQL) avec Dockerfile multi-stage durci (utilisateur non-root, image alpine).
3. Contrat OpenAPI exporté, rapport de revue sécurité et rapport de pentest.
4. Récapitulatif des choix d'architecture avec les comparaisons d'agents qui les ont motivés.

## Autonomie
Tu es autonome : choisis seul les librairies, la structure des tables, les composants UI et les détails d'implémentation. Ne me demande que : des identifiants/secrets réels, un choix entre options au prix de coût significatif, ou un déploiement hors environnement local. Pour tout le reste, décide et explique après coup.
