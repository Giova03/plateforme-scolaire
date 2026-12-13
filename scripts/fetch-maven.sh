#!/bin/bash
# Telecharge Maven 3.9.9 avec reprise (anti-crash : petites tentatives repetees)
set -u
URL="https://archive.apache.org/dist/maven/maven-3/3.9.9/binaries/apache-maven-3.9.9-bin.tar.gz"
DEST="/home/z/my-project/tools/maven.tar.gz"
ATTENDU=9102945
cd /home/z/my-project/tools || exit 1
for i in 1 2 3 4 5 6 7 8; do
  taille=$(stat -c%s "$DEST" 2>/dev/null || echo 0)
  if [ "$taille" -ge "$ATTENDU" ]; then
    echo "TELECHARGE $taille octets"
    break
  fi
  echo "Tentative $i (depuis $taille)..."
  curl -fsSL -C - -o "$DEST" "$URL" --max-time 45 && break
  sleep 8
done
taille=$(stat -c%s "$DEST" 2>/dev/null || echo 0)
if [ "$taille" -ge "$ATTENDU" ]; then
  tar xzf "$DEST" && echo EXTRAIT && /home/z/my-project/tools/apache-maven-3.9.9/bin/mvn -version | head -2
else
  echo "INCOMPLET $taille/$ATTENDU"
  exit 1
fi
