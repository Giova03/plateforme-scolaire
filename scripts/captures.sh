#!/usr/bin/env bash
# Captures d'ecran Scolaria — demarre backend + serveur statique, navigue, capture, ferme.
set -u
cd /home/z/my-project
pkill -f scolaria-backend 2>/dev/null; pkill -f serve-dist 2>/dev/null; sleep 1

env DB_HOST=127.0.0.1 DB_PORT=5433 DB_NAME=scolaria DB_USERNAME=postgres DB_PASSWORD= \
  JWT_SECRET="dev-scolaria-secret-cle-hmac-32-chars-minimum-xyz" SPRINGDOC_ENABLED=true CORS_ORIGINS="http://localhost:3000,http://127.0.0.1:3000" \
  FLYWAY_LOCATIONS="classpath:db/migration,classpath:db/demo" \
  nohup java -jar backend/target/scolaria-backend-1.2.0.jar > logs/boot-server.log 2>&1 &
echo "backend lance"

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

mkdir -p /tmp/render
agent-browser set viewport 1440 900
agent-browser open http://localhost:3000/connexion
agent-browser wait --load networkidle
agent-browser screenshot /tmp/render/01-connexion-clair.png

agent-browser eval "const i=document.querySelector('input[type=email]');i.value='claire.fontaine@scolaria.fr';i.dispatchEvent(new Event('input',{bubbles:true}));"
agent-browser eval "const p=document.querySelector('input[type=password]');p.value='Demo!Scolaria2026';p.dispatchEvent(new Event('input',{bubbles:true}));"
agent-browser eval "document.querySelector('button[type=submit]').click();"
agent-browser wait --url "/tableau-de-bord"
agent-browser wait --load networkidle
sleep 1
agent-browser screenshot /tmp/render/02-tableau-de-bord-admin.png

page() {
  agent-browser open "http://localhost:3000/$1"
  agent-browser wait --load networkidle
  sleep 1
  agent-browser screenshot "/tmp/render/$2"
}

page "eleves" 03-eleves.png
page "classes" 04-classes.png
page "notes" 05-notes.png
page "bulletin" 06-bulletin.png
page "emploi-du-temps" 07-edt.png
page "messagerie" 08-messagerie.png
page "utilisateurs" 09-utilisateurs.png

agent-browser eval "document.querySelector('button[aria-label=\"Basculer le mode sombre\"]').click();"
sleep 1
agent-browser screenshot /tmp/render/10-tableau-de-bord-sombre.png

page "messagerie" 11-messagerie-sombre.png

agent-browser open http://localhost:3000/page-inexistante
agent-browser wait --load networkidle
agent-browser screenshot /tmp/render/12-introuvable.png

agent-browser close
echo "captures terminees"
