# Scolaria — API backend

API Spring Boot 3.4 (Java 21) de la plateforme de gestion scolaire : eleves, classes,
notes (0-20), bulletins, emploi du temps et messagerie. Securite par JWT avec rotation
des jetons de rafraichissement, rôles ADMIN / PROFESSEUR / PARENT / ELEVE et controle
de perimetre anti-IDOR sur chaque endpoint.

## Demarrage rapide (developpement)

```bash
# 1. PostgreSQL 17 accessible et une base "scolaria" vide
# 2. Copier les variables
cp .env.example .env    # puis renseigner DB_PASSWORD et JWT_SECRET (32 caracteres minimum)

# 3. Lancer (depuis le dossier backend/)
./mvnw spring-boot:run
```

Variables reconnues : `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`,
`JWT_SECRET`, `CORS_ORIGINS`, `SPRING_PROFILES_ACTIVE`, `SPRINGDOC_ENABLED`,
`FLYWAY_LOCATIONS` (ajouter `classpath:db/demo` pour charger les donnees de demonstration).

## Production

- `ddl-auto=validate` : le schema est géré exclusivement par Flyway (`V1__init.sql`).
- springdoc desactive par defaut (`SPRINGDOC_ENABLED=false`) ; Swagger uniquement en dev.
- `/actuator/**` restreint au rôle ADMIN.
- Image Docker durcie : utilisateur non root, `no-new-privileges`, arret gracieux.
- Voir `docker-compose.yml` a la racine du depot.

## Tests

```bash
./mvnw test    # 101 tests unitaires (JUnit 5 + Mockito), aucun acces reseau requis
```

Les parcours critiques de bout en bout sont verifies par `scripts/smoke.sh`
(connexion par role, saisie de notes, consultation parent, messagerie).

## Points de securite

- BCrypt (cout 12) ; jeton d'acces HS256 de 15 minutes ; refresh de 30 jours
  stocke en SHA-256, en rotation, avec revocation de la famille en cas de reutilisation.
- Limitation de debit sur `/api/auth/connexion` : 10 echecs / 5 minutes / (email, IP) → 429 + `Retry-After`.
- Erreurs RFC 7807 en francais ; 404 uniforme pour tout acces hors perimetre.
- Journal d'audit des actions sensibles (`audit_log`).

## Contrat d'API

`docs/openapi.yaml` (v1.2.0). Documentation interactive si active :
`http://localhost:8080/swagger-ui.html` (profil dev seulement).
