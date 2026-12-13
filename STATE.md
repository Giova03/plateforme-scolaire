# Scolaria — point de reprise (mis a jour apres chaque etape)

## Etat au 2026-12-13 14:00 UTC
- BACKEND COMPILÉ ET FONCTIONNEL : 58 fichiers, smoke tests 44/44 OK (scripts/smoke.sh).
- environnement : JDK complet tools/jdk21/usr/lib/jvm/java-21-openjdk-amd64 (javac OK) ; Maven tools/apache-maven-3.9.9 ;
  PostgreSQL 17.2 tools/pg-bin sur 127.0.0.1:5433 (serveur demarre, base scolaria reset + V1+V2 appliques).
- COMMANDE TEST BACK : cd backend && JAVA_HOME=/home/z/my-project/tools/jdk21/usr/lib/jvm/java-21-openjdk-amd64 \
  /home/z/my-project/tools/apache-maven-3.9.9/bin/mvn -Dmaven.repo.local=/home/z/my-project/.m2/repository test
- COMMANDE BOOT : env DB_HOST=127.0.0.1 DB_PORT=5433 DB_NAME=scolaria DB_USERNAME=postgres DB_PASSWORD= \
  JWT_SECRET="dev-scolaria-secret-cle-hmac-32-chars-minimum-xyz" SPRINGDOC_ENABLED=true \
  FLYWAY_LOCATIONS="classpath:db/migration,classpath:db/demo" java -jar backend/target/scolaria-backend-1.2.0.jar
- ATTENTION anti-crash : pkill -f scolaria-backend avant tout boot (sinon port 8080 occupe par un vieux serveur) ;
  verifier "Started ScolariaApplication" dans logs/boot-server.log avant les tests ; Write et Bash dependants
  dans des messages SEPARES ; process nohup meurent entre les messages (faire les longues operations en synchrone).
- Seed : scripts/seedgen/gen-seed.mjs (npm i bcryptjs d'abord). Emails sans accents : leo.durand@eleve.scolaria.fr etc.
- Client SQL (remplace psql) : DB_URL=jdbc:postgresql://127.0.0.1:5433/scolaria java -cp .m2/.../postgresql-42.7.4.jar scripts/DbCli.java "SQL"

## Reste a faire
- [ ] Tests unitaires backend (JUnit+Mockito, cible >= 80) — en cours
- [ ] Frontend Angular 19.2 complet + vitest + build production
- [ ] openapi.yaml (contrat v1.2.0)
- [ ] Rapports : revue securite, pentest localhost, choix d'architecture
- [ ] Docker : compose + Dockerfile non-root x2 + nginx CSP ; workflows GitHub Actions (fichiers CI sans identifiants)
- [ ] Docs : README backend/frontend, DEMO-COMPTES.md
- [ ] Captures navigateur, git local, livrables download/

## Resultats smoke (44/44)
auth (admin/prof/parent/eleve, 401 uniforme, 429+Retry-After, rotation, reutilisation→famille revolée),
IDOR 404, notes (201/400/409/403/404), bulletin (11.07, 6 lignes), EDT (4 roles, 400 admin sans classeId),
messagerie (matrice, fils, lecture, eleve 403), RFC 7807 francais.
