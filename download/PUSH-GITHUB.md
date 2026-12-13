# Publier Scolaria sur GitHub — procédure sécurisée

## Avertissement important : jeton compromis

Un jeton d'accès personnel GitHub a été collé en clair dans la conversation.
**Il doit être révoqué immédiatement**, même s'il n'a pas été utilisé :

1. Ouvrez https://github.com/settings/tokens
2. Repérez le jeton concerné (jeton fine-grained récent), cliquez sur **Delete**.
3. Un jeton divulgué peut être exploité par quiconque le voit : considérez-le comme perdu.

Par mesure de sécurité, le jeton fourni n'a **ni été utilisé, ni enregistré, ni transmis** :
aucune commande de ce projet ne le contient.

## Pourquoi cette procédure

Le push vers GitHub exige une authentification. La méthode sûre consiste à
**ne jamais coller un jeton dans la conversation, dans une commande, ni dans un fichier**.
GitHub propose des mécanismes prévus pour cela.

## Étapes côté utilisateur (une seule fois, ~3 minutes)

### 1. Révoquer l'ancien jeton

Voir ci-dessus.

### 2. Créer le dépôt

- https://github.com/new
- Nom : `scolaria` — Visibilité : **Private** recommandée (données de démonstration élèves).
- Ne pas initialiser avec README (le dépôt local existe déjà).

### 3. Créer un jeton à périmètre minimal

- https://github.com/settings/personal-access-tokens/new (jeton *fine-grained*)
- **Repository access** : uniquement `scolaria`.
- **Permissions** : `Contents` → `Read and write`. Rien d'autre.
- **Expiration** : la plus courte possible (7 jours convient).

### 4. Connecter le dépôt local et pousser

Sur la machine où se trouve le projet (ou dans le sandbox) :

```bash
cd /home/z/my-project
git remote add origin https://github.com/<VOTRE-COMPTE>/scolaria.git
git push -u origin main
```

Au moment du push, Git demandera l'identifiant :
- **utilisateur** : votre nom de compte GitHub ;
- **mot de passe** : collez le jeton créé à l'étape 3 (GitHub n'accepte plus les mots de passe).

Le jeton ainsi saisi va dans le gestionnaire d'identifiants de Git, **pas** dans la
conversation ni dans l'historique des commandes. Alternative : `gh auth login`
(GitHub CLI) puis push sans rien coller.

### 5. Vérifier l'intégration continue

Le dépôt contient `.github/workflows/ci.yml` : à chaque push, GitHub Actions
compile le backend (Maven, tests) et le frontend (build de production).
Aucun secret n'est nécessaire : le workflow n'utilise que le jeton standard
`GITHUB_TOKEN`, fourni automatiquement par GitHub.

## État du dépôt prêt à pousser

- Branche `main`, 4 commits, arborescence : `backend/`, `frontend/`, `docs/`,
  `scripts/`, `docker-compose.yml`, `STATE.md`.
- `.env` **n'est plus suivi** (retiré de git, présent dans `.gitignore`) ;
  les valeurs qu'il contenait dans l'historique étaient de simples chemins de
  démonstration, sans aucun secret.
- `skills/` (outils internes tiers) a été retiré du suivi : le dépôt ne contient
  que le code du projet.
- Sauvegardes locales : `download/scolaria-depot.bundle` (historique complet
  restorable via `git clone scolaria-depot.bundle`) et `download/scolaria-sources.zip`.
