#!/bin/bash
# Telecharge et extrait PostgreSQL 17.2 (binaires zonky) pour le serveur local
set -u
URL="https://repo.maven.apache.org/maven2/io/zonky/test/postgres/embedded-postgres-binaries-linux-amd64/17.2.0/embedded-postgres-binaries-linux-amd64-17.2.0.jar"
DEST="/home/z/my-project/tools/pg-binaries.jar"
cd /home/z/my-project/tools || exit 1
for i in $(seq 1 20); do
  curl -fsSL -C - -o "$DEST" "$URL" --max-time 45 && break
  taille=$(stat -c%s "$DEST" 2>/dev/null || echo 0)
  echo "Tentative $i terminee, taille=$taille"
  if [ "$taille" -gt 18000000 ]; then break; fi
  sleep 5
done
taille=$(stat -c%s "$DEST" 2>/dev/null || echo 0)
echo "TAILLE_FINALE=$taille"
if [ "$taille" -lt 14000000 ]; then echo "INCOMPLET"; exit 1; fi
mkdir -p pg-extract && cd pg-extract && jar xf ../pg-binaries.jar postgres-linux-x86_64.txz 2>/dev/null || unzip -o ../pg-binaries.jar postgres-linux-x86_64.txz > /dev/null
ls -lh postgres-linux-x86_64.txz && tar xJf postgres-linux-x86_64.txz && echo EXTRAIT && ls bin/ | head -6
