#!/usr/bin/env bash
# Diagnostic du login UI : demarre le stack, capture la requete reseau et l'etat du formulaire.
set -u
cd /home/z/my-project
pkill -f scolaria-backend 2>/dev/null; pkill -f serve-dist 2>/dev/null; sleep 1

env DB_HOST=127.0.0.1 DB_PORT=5433 DB_NAME=scolaria DB_USERNAME=postgres DB_PASSWORD= \
  JWT_SECRET="dev-scolaria-secret-cle-hmac-32-chars-minimum-xyz" SPRINGDOC_ENABLED=true \
  FLYWAY_LOCATIONS="classpath:db/migration,classpath:db/demo" \
  nohup java -jar backend/target/scolaria-backend-1.2.0.jar > logs/boot-server.log 2>&1 &

code=000
for i in $(seq 1 60); do
  code=$(curl -s -o /dev/null -w "%{http_code}" -X POST http://127.0.0.1:8080/api/auth/connexion \
    -H "Content-Type: application/json" \
    -d '{"email":"claire.fontaine@scolaria.fr","motDePasse":"Demo!Scolaria2026"}' 2>/dev/null || true)
  [ "$code" = "200" ] && break
  sleep 1
done
echo "backend pret (code=$code)"

nohup node scripts/serve-dist.mjs > logs/serve-dist.log 2>&1 &
sleep 2

agent-browser open http://localhost:3000/connexion
agent-browser wait --load networkidle
agent-browser eval "const i=document.querySelector('input[type=email]');i.value='claire.fontaine@scolaria.fr';i.dispatchEvent(new Event('input',{bubbles:true}));const p=document.querySelector('input[type=password]');p.value='Demo!Scolaria2026';p.dispatchEvent(new Event('input',{bubbles:true}));JSON.stringify({email:i.value, mdp:p.value, validite:i.checkValidity()&&p.checkValidity()})"
agent-browser eval "document.querySelector('button[type=submit]').click();"
sleep 4
echo "--- URL ---"
agent-browser get url
echo "--- RESEAU ---"
agent-browser network requests --filter api
echo "--- STOCKAGE ---"
agent-browser storage local
echo "--- ERREURS PAGE ---"
agent-browser errors
agent-browser close
echo "diagnostic termine"
