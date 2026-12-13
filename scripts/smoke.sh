#!/usr/bin/env bash
# Scolaria — smoke tests API (serveur attendu sur 127.0.0.1:8080)
set -u
B=http://127.0.0.1:8080
R=/tmp/smoke
mkdir -p $R
OK=0; KO=0
code() { curl -s -o "$1" -w "%{http_code}" "${@:2}"; }
check() { local desc="$1" attendu="$2" recu="$3"
  if [ "$attendu" = "$recu" ]; then OK=$((OK+1)); echo "OK   $desc ($recu)"
  else KO=$((KO+1)); echo "KO   $desc (attendu $attendu, recu $recu)"; fi }
jqv() { python3 -c "import json,sys;print(json.load(open(sys.argv[1]))$2)" "$1" 2>/dev/null; }

# ---- Authentification ----
c=$(code $R/admin.json -H "Content-Type: application/json" -d '{"email":"claire.fontaine@scolaria.fr","motDePasse":"Demo!Scolaria2026"}' $B/api/auth/connexion)
check "connexion admin" 200 "$c"
TOKEN=$(jqv $R/admin.json "['accessToken']")
REFRESH_ADMIN=$(jqv $R/admin.json "['refreshToken']")
AH="Authorization: Bearer $TOKEN"

c=$(code $R/bad.json -H "Content-Type: application/json" -d '{"email":"claire.fontaine@scolaria.fr","motDePasse":"faux"}' $B/api/auth/connexion)
check "mot de passe faux -> 401" 401 "$c"

c=$(code $R/inconnu.json -H "Content-Type: application/json" -d '{"email":"x.y@scolaria.fr","motDePasse":"faux123456"}' $B/api/auth/connexion)
check "email inconnu -> 401 (indistinguable)" 401 "$c"

c=$(code $R/nat.json $B/api/profil)
check "profil sans jeton -> 401" 401 "$c"

c=$(code $R/profil.json -H "$AH" $B/api/profil)
check "profil admin -> 200" 200 "$c"

# ---- Referentiel ----
c=$(code $R/classes.json -H "$AH" $B/api/classes)
NB=$(python3 -c "import json;print(len(json.load(open('$R/classes.json'))))" 2>/dev/null)
check "nombre de classes" 9 "$NB"

c=$(code $R/matieres.json -H "$AH" $B/api/matieres)
NB=$(python3 -c "import json;print(len(json.load(open('$R/matieres.json'))))" 2>/dev/null)
check "nombre de matieres" 8 "$NB"

c=$(code $R/periodes.json -H "$AH" $B/api/periodes)
T1=$(python3 -c "import json;d=json.load(open('$R/periodes.json'));print(int(d[0]['ouverte']))" 2>/dev/null)
T2=$(python3 -c "import json;d=json.load(open('$R/periodes.json'));print(int(d[1]['ouverte']))" 2>/dev/null)
check "T1 fermee" 0 "$T1"
check "T2 ouverte" 1 "$T2"

# ---- Eleves / scoping ----
c=$(code $R/eleves.json -H "$AH" "$B/api/eleves?taille=5&page=0")
TOTAL=$(jqv $R/eleves.json "['total']")
check "total eleves (ADMIN)" 222 "$TOTAL"

c=$(code $R/eleve50.json -H "$AH" $B/api/eleves/50)
check "detail eleve 50 (ADMIN)" 200 "$c"

# Parent Fabien Colin (uid15) — enfants 120 et 121
c=$(code $R/parent.json -H "Content-Type: application/json" -d '{"email":"fabien.colin@scolaria.fr","motDePasse":"Demo!Scolaria2026"}' $B/api/auth/connexion)
TOKENP=$(jqv $R/parent.json "['accessToken']")
AHP="Authorization: Bearer $TOKENP"

c=$(code $R/idor.json -H "$AHP" $B/api/eleves/1)
check "IDOR : enfant d'autrui -> 404" 404 "$c"

c=$(code $R/enfant.json -H "$AHP" $B/api/eleves/120)
check "son enfant -> 200" 200 "$c"

c=$(code $R/bull.json -H "$AHP" "$B/api/eleves/120/bulletin?periodeId=1")
check "bulletin T1 de son enfant" 200 "$c"
MOY=$(jqv $R/bull.json "['moyenneGenerale']")
if [ "$MOY" != "None" ] && [ -n "$MOY" ]; then OK=$((OK+1)); echo "OK   moyenne generale presente ($MOY)"; else KO=$((KO+1)); echo "KO   moyenne generale absente"; fi
NL=$(python3 -c "import json;print(len(json.load(open('$R/bull.json'))['lignes']))" 2>/dev/null)
if [ "$NL" -ge 1 ] 2>/dev/null; then OK=$((OK+1)); echo "OK   lignes bulletin ($NL)"; else KO=$((KO+1)); echo "KO   lignes bulletin vides"; fi

c=$(code $R/bull409.json -H "$AHP" "$B/api/eleves/120/bulletin")
check "bulletin sans periodeId -> 400" 400 "$c"

# ---- Notes (PROFESSEUR Julien Perrin, uid3) ----
c=$(code $R/prof.json -H "Content-Type: application/json" -d '{"email":"julien.perrin@scolaria.fr","motDePasse":"Demo!Scolaria2026"}' $B/api/auth/connexion)
TOKENF=$(jqv $R/prof.json "['accessToken']")
AHF="Authorization: Bearer $TOKENF"

c=$(code $R/mesens.json -H "$AHF" $B/api/mes-enseignements)
NB=$(python3 -c "import json;print(len(json.load(open('$R/mesens.json'))))" 2>/dev/null)
check "mes-enseignements (PROF)" 9 "$NB"

c=$(code $R/note_ok.json -H "$AHF" -H "Content-Type: application/json" -d '{"eleveId":120,"enseignementId":14,"periodeId":2,"valeur":15.5,"coefficient":1,"intitule":"Devoir smoke","dateNote":"2026-01-15"}' $B/api/notes)
check "creation note T2 -> 201" 201 "$c"
NOTE_ID=$(jqv $R/note_ok.json "['id']")

c=$(code $R/note_pas.json -H "$AHF" -H "Content-Type: application/json" -d '{"eleveId":120,"enseignementId":14,"periodeId":2,"valeur":15.3,"coefficient":1,"intitule":"Devoir","dateNote":"2026-01-15"}' $B/api/notes)
check "valeur pas multiple de 0,25 -> 400" 400 "$c"

c=$(code $R/note_21.json -H "$AHF" -H "Content-Type: application/json" -d '{"eleveId":120,"enseignementId":14,"periodeId":2,"valeur":20.5,"coefficient":1,"intitule":"Devoir","dateNote":"2026-01-15"}' $B/api/notes)
check "valeur > 20 -> 400" 400 "$c"

c=$(code $R/note_t1.json -H "$AHF" -H "Content-Type: application/json" -d '{"eleveId":120,"enseignementId":14,"periodeId":1,"valeur":15,"coefficient":1,"intitule":"Devoir","dateNote":"2025-10-01"}' $B/api/notes)
check "periode T1 fermee -> 409" 409 "$c"

c=$(code $R/note_ens.json -H "$AHF" -H "Content-Type: application/json" -d '{"eleveId":120,"enseignementId":25,"periodeId":2,"valeur":15,"coefficient":1,"intitule":"Devoir","dateNote":"2026-01-15"}' $B/api/notes)
check "enseignement hors perimetre -> 404" 404 "$c"

c=$(code $R/note_parent.json -H "$AHP" -H "Content-Type: application/json" -d '{"eleveId":120,"enseignementId":14,"periodeId":2,"valeur":15,"coefficient":1,"intitule":"Devoir","dateNote":"2026-01-15"}' $B/api/notes)
check "parent ne saisit pas de note -> 403" 403 "$c"

c=$(code $R/note_mod.json -H "$AHF" -X PUT -H "Content-Type: application/json" -d '{"valeur":16.75,"coefficient":2,"intitule":"Devoir smoke modifie","dateNote":"2026-01-20"}' $B/api/notes/$NOTE_ID)
check "modification note -> 200" 200 "$c"

c=$(code $R/note_del.json -H "$AHF" -X DELETE $B/api/notes/$NOTE_ID)
check "suppression note -> 204" 204 "$c"

# ---- Emploi du temps ----
c=$(code $R/edt_admin.json -H "$AH" $B/api/emploi-du-temps)
check "EDT admin sans classeId -> 400" 400 "$c"

c=$(code $R/edt_admin2.json -H "$AH" "$B/api/emploi-du-temps?classeId=1")
NB=$(python3 -c "import json;print(len(json.load(open('$R/edt_admin2.json'))))" 2>/dev/null)
check "EDT classe 1 (ADMIN)" 6 "$NB"

c=$(code $R/edt_parent.json -H "$AHP" $B/api/emploi-du-temps)
check "EDT parent -> 200" 200 "$c"

c=$(code $R/eleve.json -H "Content-Type: application/json" -d '{"email":"leo.durand@eleve.scolaria.fr","motDePasse":"Demo!Scolaria2026"}' $B/api/auth/connexion)
TOKENE=$(jqv $R/eleve.json "['accessToken']")
AHE="Authorization: Bearer $TOKENE"

c=$(code $R/edt_eleve.json -H "$AHE" $B/api/emploi-du-temps)
NB=$(python3 -c "import json;print(len(json.load(open('$R/edt_eleve.json'))))" 2>/dev/null)
check "EDT eleve (classe 6e A)" 6 "$NB"

c=$(code $R/mes_notes.json -H "$AHE" "$B/api/notes?eleveId=1&periodeId=1")
NB=$(python3 -c "import json;print(len(json.load(open('$R/mes_notes.json'))))" 2>/dev/null)
if [ "$NB" -ge 5 ] 2>/dev/null; then OK=$((OK+1)); echo "OK   notes de l'eleve ($NB)"; else KO=$((KO+1)); echo "KO   notes de l'eleve ($NB)"; fi

# ---- Messagerie ----
c=$(code $R/msg_eleve.json -H "$AHE" $B/api/messages)
check "eleve -> messagerie 403" 403 "$c"

c=$(code $R/msg_recus.json -H "$AH" "$B/api/messages?boite=recus")
check "boite admin recus -> 200" 200 "$c"

c=$(code $R/dest.json -H "$AHP" $B/api/messages/destinataires)
ROLES=$(python3 -c "import json;print(sorted(set(d['role'] for d in json.load(open('$R/dest.json')))))" 2>/dev/null)
echo "     destinataires possibles pour PARENT : $ROLES"

c=$(code $R/msg_ok.json -H "$AHP" -H "Content-Type: application/json" -d '{"destinataireId":3,"objet":"Demande smoke","contenu":"Bonjour, un echange au sujet des resultats, svp."}' $B/api/messages)
check "parent -> prof (matrice) -> 201" 201 "$c"
MSG_ID=$(jqv $R/msg_ok.json "['id']")
FIL=$(jqv $R/msg_ok.json "['filUuid']")

c=$(code $R/msg_hors.json -H "$AHP" -H "Content-Type: application/json" -d '{"destinataireId":12,"objet":"Entre parents","contenu":"Bonjour"}' $B/api/messages)
check "parent -> autre parent -> 400" 400 "$c"

c=$(code $R/msg_sans.json -H "$AHP" -H "Content-Type: application/json" -d '{"destinataireId":3,"objet":"","contenu":""}' $B/api/messages)
check "objet/contenu vides -> 400" 400 "$c"

c=$(code $R/msg_prof.json -H "$AHF" -H "Content-Type: application/json" -d '{"destinataireId":15,"objet":"RE : Demande smoke","contenu":"Bien sur, jeudi 16 h.","reponseAId":'$MSG_ID'}' $B/api/messages)
check "reponse prof dans le fil -> 201" 201 "$c"

c=$(code $R/msg_fil.json -H "$AHP" $B/api/messages/fil/$FIL)
NB=$(python3 -c "import json;print(len(json.load(open('$R/msg_fil.json'))['messages']))" 2>/dev/null)
check "fil contient 2 messages" 2 "$NB"

c=$(code $R/msg_lu.json -H "$AHF" -X POST $B/api/messages/$MSG_ID/lecture)
check "marquer lu par prof -> 204" 204 "$c"

c=$(code $R/msg_idor.json -H "$AH" $B/api/messages/$MSG_ID)
check "message d'un autre fil -> 404" 404 "$c"

# ---- Rotation du refresh ----
c=$(code $R/ref1.json -H "Content-Type: application/json" -d "{\"refreshToken\":\"$REFRESH_ADMIN\"}" $B/api/auth/rafraichir)
check "rafraichissement -> 200" 200 "$c"
REF2=$(jqv $R/ref1.json "['refreshToken']")

c=$(code $R/ref2.json -H "Content-Type: application/json" -d "{\"refreshToken\":\"$REFRESH_ADMIN\"}" $B/api/auth/rafraichir)
check "reutilisation jeton -> 401" 401 "$c"

c=$(code $R/ref3.json -H "Content-Type: application/json" -d "{\"refreshToken\":\"$REF2\"}" $B/api/auth/rafraichir)
check "famille revoquee -> 401" 401 "$c"

# ---- Limitation de debit (en dernier, pour ne pas perturber les autres tests) ----
for i in $(seq 1 10); do
  curl -s -o /dev/null -H "Content-Type: application/json" -d '{"email":"sophie.marchand@scolaria.fr","motDePasse":"faux-totalement"}' $B/api/auth/connexion
done
RETRY=$(curl -s -D - -o /dev/null -H "Content-Type: application/json" -d '{"email":"sophie.marchand@scolaria.fr","motDePasse":"faux-totalement"}' $B/api/auth/connexion | grep -i "retry-after" | tr -d '\r' | awk '{print $2}')
c=$(curl -s -o $R/rl.json -w "%{http_code}" -H "Content-Type: application/json" -d '{"email":"sophie.marchand@scolaria.fr","motDePasse":"faux-totalement"}' $B/api/auth/connexion)
check "11e echec -> 429" 429 "$c"
echo "     Retry-After : ${RETRY:-absent}"

# ---- Recapitulatif ----
echo "=============================="
echo "RESULTAT : OK=$OK KO=$KO"
[ "$KO" = "0" ]
