# Scolaria — point de reprise (mis a jour apres chaque etape)

## Etat au 2026-12-13 15:00 UTC
- Interface enrichie : bibliotheque de 8 illustrations SVG (core/illustrations.ts) + 23 icones
  (core/icones.ts), adaptees clair/sombre. Vitest 25/25 vert, build production 389 ko OK.
- Verifications visuelles effectuees (agent-browser, scripts/captures.sh) : connexion, tableau de
  bord, eleves, classes, notes, bulletin, EDT, messagerie, utilisateurs, mode sombre, 404 — 12 captures
  dans download/captures/.
- CORRECTION IMPORTANTE : CORS whitelist = http://localhost:3000 uniquement. Ne pas ouvrir le
  frontend de demo via 127.0.0.1 (sinon 403 sur /api/auth/connexion). scripts/serve-dist.mjs sert
  dist + proxy /api -> 8080.
- processus nohup meurent ENTRE les messages : scripts/captures.sh redemarre backend+serveur puis
  capture tout en une seule execution synchrone.
- COMMANDE BOOT : env DB_HOST=127.0.0.1 DB_PORT=5433 DB_NAME=scolaria DB_USERNAME=postgres
  DB_PASSWORD= JWT_SECRET="dev-scolaria-secret-cle-hmac-32-chars-minimum-xyz" SPRINGDOC_ENABLED=true
  CORS_ORIGINS="http://localhost:3000,http://127.0.0.1:3000"
  FLYWAY_LOCATIONS="classpath:db/migration,classpath:db/demo" java -jar backend/target/scolaria-backend-1.2.0.jar
- COMMANDE TEST BACK : cd backend && JAVA_HOME=/home/z/my-project/tools/jdk21/usr/lib/jvm/java-21-openjdk-amd64 \
  /home/z/my-project/tools/apache-maven-3.9.9/bin/mvn -Dmaven.repo.local=/home/z/my-project/.m2/repository test
- pkill -f scolaria-backend avant tout boot ; verifier "Started ScolariaApplication" dans logs/boot-server.log.
- Git : 4 commits sur main. .env et skills/ DESUIS (gitignore mis a jour) — aucun secret dans l'historique.
  Sauvegardes : download/scolaria-depot.bundle (40 Mo) + download/scolaria-sources.zip (409 ko).
- PUSH GITHUB : le jeton colle en clair par l'utilisateur a ete REFUSE (non utilise, non stocke).
  Procedure securisee dans download/PUSH-GITHUB.md (revoquer le jeton, jeton fine-grained, push manuel).
  CI : .github/workflows/ci.yml se declenche au push sans secrets.

## Reste a faire
- [ ] Tests unitaires backend : cible >= 80 tests (en cours, 89/89 verts a la derniere passe, a reconfirmer)
- [ ] Independent review agent : algorithme bulletin, modele messagerie, revue securite
- [ ] Pentest localhost final (scripts/smoke.sh 44/44 a relancer apres toute modif backend)
- [ ] Docker : verifier compose + Dockerfile non-root x2 + nginx CSP
- [ ] Docs : README racine/backend/frontend a finaliser
- [ ] Push GitHub par l'utilisateur (PUSH-GITHUB.md)

## Resultats smoke (44/44, passe precedente)
auth (admin/prof/parent/eleve, 401 uniforme, 429+Retry-After, rotation, reutilisation→famille revolée),
IDOR 404, notes (201/400/409/403/404), bulletin (11.07, 6 lignes), EDT (4 roles, 400 admin sans classeId),
messagerie (matrice, fils, lecture, eleve 403), RFC 7807 francais.

## Details UI (nouveau)
- Design system inchange : Indigo nuit, Inter, cartes 10px. Illustrations = SVG inline (aucun asset
  reseau), classes Tailwind dark: pour le mode sombre, IDs de gradients prefixes sx-.
- connexion.page : heors + trame + halo + 3 pastilles ; h1 force text-nuit-100 (style global h1
  applique text-nuit-800 sinon).
- shell : items() renvoie { lien, libelle, icone }; bascule theme avec icone clair/sombre.
- tableau-de-bord : bandeau degrade (date Intl fr-FR), cartes stats avec pastilles colorees,
  etat vide notes ilustre.
- classes.page : bug corrige hover:shadow-surelevation -> shadow-surélévation (cle accentuee).
