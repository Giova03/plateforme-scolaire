# Scolaria — point de reprise (mis a jour apres chaque etape)

## Etat au 2026-12-13 16:30 UTC
- Revue independante effectuee (agent : bulletin, messagerie, securite) — aucun probleme critique.
- Correctifs appliques suite a la revue :
  1. BulletinService : moyenne generale calculee sur valeurs BRUTES (plus de double arrondi), arrondi
     unique HALF_UP ; invariant sommeCoefficients > 0 commente. Valeur demo inchanged : 11.07.
  2. MessageService : une reponse ne peut pas introduire un tiers hors du fil (404) ; contenu limite
     a 5000 caracteres (DTO + service).
  3. AuthService : hash BCrypt factice quand l email est inconnu (anti-enumeration par timing).
  4. SecuriteConfig : swagger/api-docs restreints a ADMIN.
  5. ReponsesSecurite : echappement JSON strict (RFC 7807 sur).
  6. MessageServiceTest : stub countParticipant + nouveau test repondreAvecUnTiersHorsFilDonne404.
- Verifications : backend 102/102 verts ; frontend 25/25 verts + build production 389,49 ko ;
  smoke API 44/44 (bulletin 11.07 confirme, famille revidee, 429, IDOR).
- Environnement reconstruit apres perte du sandbox : tools/jdk-21.0.13.1+2 (Temurin),
  tools/apache-maven-3.9.9, tools/pg-extract (PostgreSQL 17.2 zonky) ; base scolaria sur 5433.
- COMMANDE BOOT : pkill -f scolaria-backend ; puis
  env DB_HOST=127.0.0.1 DB_PORT=5433 DB_NAME=scolaria DB_USERNAME=postgres DB_PASSWORD=
  JWT_SECRET="dev-scolaria-secret-cle-hmac-32-chars-minimum-xyz" SPRINGDOC_ENABLED=true
  CORS_ORIGINS="http://localhost:3000,http://127.0.0.1:3000"
  FLYWAY_LOCATIONS="classpath:db/migration,classpath:db/demo" nohup java -jar backend/target/scolaria-backend-1.2.0.jar > logs/boot-server.log 2>&1
- COMMANDE TEST BACK : scripts/test-backend.sh (JAVA_HOME=tools/jdk-21.0.13.1+2, mvn 3.9.9, .m2 locale)
- COMMANDE TEST FRONT : cd frontend && npx vitest run ; build : NODE_OPTIONS=--max-old-space-size=2048 npx ng build --configuration production
- PostgreSQL local : pg_ctl -D tools/pg-data -l /tmp/scolaria-pg.log -o "-p 5433 -h 127.0.0.1" start
  (binaires : tools/pg-extract/bin ; base creee via postgres --single apres arret)
- Docker verifie : compose 3 services durcis (non root, no-new-privileges, tmpfs, healthchecks),
  CSP stricte nginx, .env requis pour DB_PASSWORD/JWT_SECRET.
- README racine cree (architecture, Docker, regles metier, tests) ; README backend/frontend existants.
- CORS whitelist = http://localhost:3000 uniquement. scripts/serve-dist.mjs sert dist + proxy /api -> 8080.
- processus nohup meurent ENTRE les messages : relancer le boot avant toute capture/API.
- Git : .env et skills/ exclus (gitignore) — aucun secret dans l'historique.
  Sauvegardes : download/scolaria-depot.bundle (40 Mo) + download/scolaria-sources.zip (409 ko).
- PUSH GITHUB : FAIT le 2026-12-13 — depot https://github.com/Giova03/plateforme-scolaire
  (branche main, remote origin configure). CI "CI Scolaria" declenchee au push sans secrets.
  JETON : celui colle en clair a ete utilise pour le push puis doit etre REVOCES immediatement
  (procedure PUSH-GITHUB.md). Aucun secret dans l'historique ; .env et skills/ exclus du suivi.

## Reste a faire
- [ ] Revocer le jeton GitHub utilise (github.com/settings/tokens) — il est apparu en clair dans la conversation.
- [ ] (Optionnel) captures navigateur rafraichies apres correctifs (12 captures dans download/captures/).

## Resultats smoke (44/44, 2026-12-13)
auth (admin/prof/parent/eleve, 401 uniforme, 429+Retry-After, rotation, reutilisation→famille revidee),
IDOR 404, notes (201/400/409/403/404), bulletin (11.07, 6 lignes), EDT (4 roles, 400 admin sans classeId),
messagerie (matrice, fils, lecture, eleve 403), RFC 7807 francais.

## Details UI
- Design system : Indigo nuit, Inter, cartes 10px. Illustrations = SVG inline (8 illustrations
  core/illustrations.ts + 23 icones core/icones.ts), aucun asset reseau, classes dark: pour le
  mode sombre, IDs de gradients prefixes sx-.
- connexion.page : heors + trame + halo + 3 pastilles ; shell : items() avec icone, bascule theme ;
  tableau-de-bord : bandeau degrade, cartes stats, etat vide ilustre ; classes.page : shadow corrige.
