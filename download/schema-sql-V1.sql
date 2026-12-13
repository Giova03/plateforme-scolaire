-- Scolaria — schema initial (V1)
-- PostgreSQL 17 — contraintes metier au niveau base + service

-- ============ Utilisateurs et authentification ============
CREATE TABLE utilisateurs (
    id              BIGSERIAL PRIMARY KEY,
    email           VARCHAR(190)  NOT NULL,
    mot_de_passe    VARCHAR(120)  NOT NULL,
    nom             VARCHAR(80)   NOT NULL,
    prenom          VARCHAR(80)   NOT NULL,
    role            VARCHAR(20)   NOT NULL CHECK (role IN ('ADMIN','PROFESSEUR','PARENT','ELEVE')),
    actif           BOOLEAN       NOT NULL DEFAULT TRUE,
    cree_le         TIMESTAMPTZ   NOT NULL DEFAULT now(),
    dernier_acces   TIMESTAMPTZ
);
CREATE UNIQUE INDEX idx_utilisateurs_email_lower ON utilisateurs (LOWER(email));

CREATE TABLE refresh_tokens (
    id              BIGSERIAL PRIMARY KEY,
    utilisateur_id  BIGINT       NOT NULL REFERENCES utilisateurs(id) ON DELETE CASCADE,
    jeton_hash      VARCHAR(64)  NOT NULL UNIQUE,
    famille         UUID         NOT NULL,
    expire_le       TIMESTAMPTZ  NOT NULL,
    cree_le         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    revoque         BOOLEAN      NOT NULL DEFAULT FALSE,
    revoque_le      TIMESTAMPTZ
);
CREATE INDEX idx_refresh_tokens_utilisateur ON refresh_tokens (utilisateur_id);
CREATE INDEX idx_refresh_tokens_famille ON refresh_tokens (famille);

-- ============ Referentiel ecole ============
CREATE TABLE professeurs (
    id              BIGSERIAL PRIMARY KEY,
    utilisateur_id  BIGINT NOT NULL UNIQUE REFERENCES utilisateurs(id) ON DELETE CASCADE
);

CREATE TABLE parents (
    id              BIGSERIAL PRIMARY KEY,
    utilisateur_id  BIGINT NOT NULL UNIQUE REFERENCES utilisateurs(id) ON DELETE CASCADE
);

CREATE TABLE matieres (
    id              BIGSERIAL PRIMARY KEY,
    libelle         VARCHAR(80) NOT NULL UNIQUE,
    code            VARCHAR(10) NOT NULL UNIQUE
);

CREATE TABLE classes (
    id                       BIGSERIAL PRIMARY KEY,
    libelle                  VARCHAR(40) NOT NULL UNIQUE,
    niveau                   VARCHAR(20) NOT NULL,
    annee_scolaire           VARCHAR(9)  NOT NULL,
    professeur_principal_id  BIGINT REFERENCES professeurs(id)
);

CREATE TABLE eleves (
    id              BIGSERIAL PRIMARY KEY,
    utilisateur_id  BIGINT UNIQUE REFERENCES utilisateurs(id) ON DELETE SET NULL,
    classe_id       BIGINT NOT NULL REFERENCES classes(id),
    prenom          VARCHAR(80) NOT NULL,
    nom             VARCHAR(80) NOT NULL,
    date_naissance  DATE,
    sexe            VARCHAR(1) CHECK (sexe IN ('F','M'))
);
CREATE INDEX idx_eleves_classe ON eleves (classe_id);

CREATE TABLE parent_eleve (
    parent_id   BIGINT NOT NULL REFERENCES parents(id) ON DELETE CASCADE,
    eleve_id    BIGINT NOT NULL REFERENCES eleves(id) ON DELETE CASCADE,
    PRIMARY KEY (parent_id, eleve_id)
);

CREATE TABLE enseignements (
    id             BIGSERIAL PRIMARY KEY,
    professeur_id  BIGINT NOT NULL REFERENCES professeurs(id),
    matiere_id     BIGINT NOT NULL REFERENCES matieres(id),
    classe_id      BIGINT NOT NULL REFERENCES classes(id),
    UNIQUE (professeur_id, matiere_id, classe_id)
);

CREATE TABLE periodes (
    id               BIGSERIAL PRIMARY KEY,
    libelle          VARCHAR(40) NOT NULL,
    annee_scolaire   VARCHAR(9)  NOT NULL,
    date_debut       DATE,
    date_fin         DATE,
    ouverte          BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (annee_scolaire, libelle)
);

-- ============ Domaine metier ============
CREATE TABLE notes (
    id               BIGSERIAL PRIMARY KEY,
    eleve_id         BIGINT NOT NULL REFERENCES eleves(id) ON DELETE CASCADE,
    enseignement_id  BIGINT NOT NULL REFERENCES enseignements(id),
    periode_id       BIGINT NOT NULL REFERENCES periodes(id),
    valeur           NUMERIC(4,2) NOT NULL CHECK (valeur >= 0 AND valeur <= 20),
    coefficient      NUMERIC(3,2) NOT NULL DEFAULT 1.00 CHECK (coefficient >= 0.5 AND coefficient <= 5),
    intitule         VARCHAR(120) NOT NULL,
    date_note        DATE NOT NULL,
    commentaire      VARCHAR(500),
    cree_par         BIGINT REFERENCES utilisateurs(id),
    cree_le          TIMESTAMPTZ NOT NULL DEFAULT now(),
    modifie_le       TIMESTAMPTZ
);
CREATE INDEX idx_notes_eleve_periode ON notes (eleve_id, periode_id);
CREATE INDEX idx_notes_enseignement_periode ON notes (enseignement_id, periode_id);

CREATE TABLE emploi_du_temps (
    id             BIGSERIAL PRIMARY KEY,
    classe_id      BIGINT NOT NULL REFERENCES classes(id),
    matiere_id     BIGINT NOT NULL REFERENCES matieres(id),
    professeur_id  BIGINT NOT NULL REFERENCES professeurs(id),
    jour           SMALLINT NOT NULL CHECK (jour BETWEEN 1 AND 5),
    heure_debut    TIME NOT NULL,
    heure_fin      TIME NOT NULL,
    salle          VARCHAR(20),
    CHECK (heure_fin > heure_debut)
);
CREATE INDEX idx_edt_classe ON emploi_du_temps (classe_id);
CREATE INDEX idx_edt_professeur ON emploi_du_temps (professeur_id);

CREATE TABLE messages (
    id               BIGSERIAL PRIMARY KEY,
    expediteur_id    BIGINT NOT NULL REFERENCES utilisateurs(id),
    destinataire_id  BIGINT NOT NULL REFERENCES utilisateurs(id),
    fil_uuid         UUID NOT NULL,
    reponse_a        BIGINT REFERENCES messages(id),
    objet            VARCHAR(150) NOT NULL,
    contenu          TEXT NOT NULL,
    lu               BOOLEAN NOT NULL DEFAULT FALSE,
    lu_le            TIMESTAMPTZ,
    cree_le          TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_messages_destinataire_lu ON messages (destinataire_id, lu);
CREATE INDEX idx_messages_expediteur ON messages (expediteur_id);
CREATE INDEX idx_messages_fil ON messages (fil_uuid, cree_le);

CREATE TABLE audit_log (
    id             BIGSERIAL PRIMARY KEY,
    utilisateur_id BIGINT,
    action         VARCHAR(60) NOT NULL,
    cible          VARCHAR(120),
    details        VARCHAR(400),
    ip             VARCHAR(45),
    cree_le        TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_audit_utilisateur ON audit_log (utilisateur_id);
CREATE INDEX idx_audit_cree_le ON audit_log (cree_le);
