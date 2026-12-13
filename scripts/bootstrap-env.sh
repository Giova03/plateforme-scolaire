#!/usr/bin/env bash
# Scolaria — bootstrap environnement idempotent (mode force)
# Relancer ce script est toujours sur : n'installe que ce qui manque.
set -u
ROOT=/home/z/my-project
TOOLS=$ROOT/tools
LOG=$ROOT/logs/bootstrap.log
mkdir -p "$TOOLS" "$ROOT/logs" "$ROOT/scripts"
exec >> "$LOG" 2>&1
echo "== bootstrap $(date -Iseconds) =="

# 1) Maven 3.9.9 (si absent)
if [ ! -x "$TOOLS/apache-maven-3.9.9/bin/mvn" ]; then
  echo "-- telechargement Maven 3.9.9"
  curl -fsSL --retry 3 -o /tmp/maven.tar.gz \
    https://archive.apache.org/dist/maven/maven-3/3.9.9/binaries/apache-maven-3.9.9-bin.tar.gz \
    && tar -xzf /tmp/maven.tar.gz -C "$TOOLS" \
    && echo "-- Maven OK" || echo "!! echec Maven"
else
  echo "-- Maven deja present"
fi

# 2) Binaires PostgreSQL 17.2 (zonky, Maven Central) — si absents
if [ ! -x "$TOOLS/pg-bin/bin/postgres" ]; then
  echo "-- telechargement binaires PostgreSQL 17.2 (zonky)"
  mkdir -p "$TOOLS/pg-dl"
  curl -fsSL --retry 3 -o "$TOOLS/pg-dl/pg.jar" \
    https://repo.maven.apache.org/maven2/io/zonky/test/postgres/embedded-postgres-binaries-linux-amd64/17.2.0/embedded-postgres-binaries-linux-amd64-17.2.0.jar
  if [ -s "$TOOLS/pg-dl/pg.jar" ]; then
    python3 - "$TOOLS/pg-dl/pg.jar" "$TOOLS/pg-dl" <<'PY'
import sys, zipfile
zipfile.ZipFile(sys.argv[1]).extractall(sys.argv[2])
PY
    cd "$TOOLS/pg-dl"
    TXZ=$(ls postgres-linux-*.txz 2>/dev/null | head -1)
    if [ -n "$TXZ" ]; then
      mkdir -p "$TOOLS/pg-bin"
      tar -xJf "$TXZ" -C "$TOOLS/pg-bin" --strip-components=1 2>/dev/null \
        || tar -xf "$TXZ" -C "$TOOLS/pg-bin" --strip-components=1
      echo "-- extraction pg-bin OK"
    else
      echo "!! txz introuvable dans le jar : $(ls)"
    fi
  else
    echo "!! echec telechargement jar zonky"
  fi
else
  echo "-- PostgreSQL deja present"
fi
"$TOOLS/pg-bin/bin/postgres" --version 2>&1 || true

# 3) Cluster de donnees + base scolaria (idempotent)
if [ ! -f "$ROOT/tools/pg-data/PG_VERSION" ]; then
  echo "-- initdb"
  "$TOOLS/pg-bin/bin/initdb" -D "$ROOT/tools/pg-data" -U postgres -A trust -E UTF8 >> "$LOG" 2>&1 \
    && echo "-- initdb OK" || echo "!! echec initdb"
fi
if ! "$TOOLS/pg-bin/bin/pg_ctl" -D "$ROOT/tools/pg-data" status >/dev/null 2>&1; then
  echo "-- demarrage PostgreSQL 127.0.0.1:5433"
  "$TOOLS/pg-bin/bin/pg_ctl" -D "$ROOT/tools/pg-data" -l /tmp/scolaria-pg.log \
    -o "-p 5433 -h 127.0.0.1" start >> "$LOG" 2>&1 \
    && echo "-- PostgreSQL demarre" || echo "!! echec demarrage PG"
else
  echo "-- PostgreSQL deja demarre"
fi
DBFOUND=$("$TOOLS/pg-bin/bin/postgres" --single -D "$ROOT/tools/pg-data" postgres -c "SELECT datname FROM pg_database;" 2>/dev/null | grep -c scolaria || true)
if [ "$DBFOUND" = "0" ]; then
  echo "-- creation base scolaria"
  echo "CREATE DATABASE scolaria;" | "$TOOLS/pg-bin/bin/postgres" --single -D "$ROOT/tools/pg-data" postgres >> "$LOG" 2>&1 \
    && echo "-- base scolaria creee" || echo "!! echec creation base"
else
  echo "-- base scolaria deja presente"
fi
echo "== bootstrap termine $(date -Iseconds) =="
