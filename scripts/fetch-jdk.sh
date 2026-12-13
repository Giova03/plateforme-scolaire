#!/bin/bash
# Telecharge JDK 21 Temurin avec reprise (anti-crash)
set -u
URL="https://api.adoptium.net/v3/binary/latest/21/ga/linux/x64/jdk/hotspot/normal/eclipse"
DEST="/home/z/my-project/tools/jdk21.tar.gz"
cd /home/z/my-project/tools || exit 1
for i in $(seq 1 20); do
  curl -fsSL -C - -o "$DEST" "$URL" --max-time 45 && break
  taille=$(stat -c%s "$DEST" 2>/dev/null || echo 0)
  echo "Tentative $i terminee, taille=$taille"
  if [ "$taille" -gt 180000000 ]; then break; fi
  sleep 5
done
taille=$(stat -c%s "$DEST" 2>/dev/null || echo 0)
echo "TAILLE_FINALE=$taille"
if [ "$taille" -gt 180000000 ]; then
  tar xzf "$DEST" && echo EXTRAIT && ls -d /home/z/my-project/tools/jdk-21* && /home/z/my-project/tools/jdk-21*/bin/javac -version
else
  echo "INCOMPLET"
  exit 1
fi
