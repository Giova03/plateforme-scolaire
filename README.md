# Scolaria — plateforme de gestion scolaire

Plateforme complete pour etablissements scolaires francais : eleves, classes,
notes sur 20, bulletins, emploi du temps et messagerie familles-equipe.
Toutes les regles metier suivent le systeme francais (notes 0-20 par pas de
0,25, coefficients, trimestres) et l'interface est entierement en francais.

## Architecture

| Composant | Technologie | Port |
|---|---|---|
| Backend | Spring Boot 3.4, Java 21, PostgreSQL 17, Flyway, JWT (rotation) | 8080 |
| Frontend | Angular 19.2 standalone, signals, Tailwind 3.4, mode sombre | 3000 (dev) / 8081 (prod) |
| Contrat API | `backend/docs/openapi.yaml` (OpenAPI 3.1) | - |
| CI | `.github/workflows/ci.yml` (tests backend + frontend au push) | - |

Design system « Indigo nuit » : palette indigo foncee, police Inter, cartes
a coins doux, illustrations SVG inline adaptees aux modes clair et sombre.

## Demarrage rapide avec Docker

```bash
# 1. Creer un fichier .env a la racine (obligatoire)
cat > .env << 'EOF'
DB_NAME=scolaria
DB_USERNAME=scolaria
DB_PASSWORD=un-mot-de-passe-fort
JWT_SECRET=une-cle-hmac-dau-moins-32-caracteres
CORS_ORIGINS=http://localhost:8081
EOF

# 2. Construire et demarrer (base de donnees + API + interface)
docker compose up --build

# 3. Ouvrir http://localhost:8081
```

Les trois conteneurs sont durcis : utilisateur non root, `no-new-privileges`,
tmpfs pour les ecritures, healthchecks et dependance conditionnelle (l'API ne
demarre qu'apres que PostgreSQL est pret). nginx applique une CSP stricte et
sert l'API en proxy inverse.

## Demarrage en developpement

```bash
# Backend (dossier backend/) : PostgreSQL 17 requis sur le port 5432
cp .env.example .env  # puis renseigner DB_PASSWORD et JWT_SECRET
./mvnw spring-boot:run

# Frontend (dossier frontend/) : proxy /api vers 8080
npm install
npm start             # http://localhost:3000
```

Jeu de donnees de demonstration : `docs/DEMO-COMPTES.md` liste les 19 comptes
(admin, professeurs, parents, eleves) avec leurs identifiants.

## Regles metier principales

- **Notes** : valeur 0-20 par pas de 0,25, coefficient 0,5 a 5 ; la saisie est
  refusee (409) si la periode est fermee.
- **Bulletin** : moyenne par matiere = somme(note x coefficient) / somme des
  coefficients ; moyenne generale ponderee par les matieres ; arrondi HALF_UP
  a 2 decimales, sans double arrondi.
- **Emploi du temps** : l'eleve voit son classe, le parent celles de ses
  enfants, le professeur ses cours, l'admin doit preciser une classe.
- **Messagerie** : matrice de permissions stricte (un eleve ne peut pas
  ecrire ; un professeur ecrit a l'admin, ses collegues et les parents de ses
  eleves) ; les reponses ne peuvent pas introduire de tiers dans un fil.
- **Securite** : JWT 15 min + jetons de rafraichissement avec rotation et
  revocation de famille, BCrypt 12, limitation de tentatives de connexion,
  controle de perimetre anti-IDOR (404 uniforme), reponses d'erreur RFC 7807
  en francais, journal d'audit.

## Tests

```bash
# Backend (dossier backend/)
./mvnw test                      # 102 tests unitaires

# Frontend (dossier frontend/)
npm test                         # 25 tests vitest

# Smoke API (serveur demarre sur 8080)
bash scripts/smoke.sh            # 44 verifications de bout en bout
```

## Documentation

- `backend/README.md` — API, variables d'environnement, endpoints
- `frontend/README.md` — structure de l'application, design system
- `docs/openapi.yaml` — contrat d'interface complet
- `docs/rapport-securite.md` — mesures de securite et releve de tests
- `docs/rapport-pentest.md` — injections, IDOR, authentification
- `docs/choix-architecture.md` — decision d'architecture
- `STATE.md` — point de reprise du developpement
