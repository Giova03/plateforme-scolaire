-- Scolaria v3 — fondations (V3) : vie scolaire, finance, communication, Guardian AI, deliberation
-- Migration strictement additive : aucune modification des tables V1/V2.

-- ============ Vie scolaire ============
CREATE TABLE absences (
    id           BIGSERIAL PRIMARY KEY,
    eleve_id     BIGINT       NOT NULL REFERENCES eleves(id) ON DELETE CASCADE,
    date_abs     DATE         NOT NULL,
    demi_journee SMALLINT     NOT NULL DEFAULT 1 CHECK (demi_journee IN (1, 2)),
    justifiee    BOOLEAN      NOT NULL DEFAULT FALSE,
    motif        VARCHAR(300),
    cree_par     BIGINT       REFERENCES utilisateurs(id),
    cree_le      TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_absences_eleve ON absences (eleve_id, date_abs);
CREATE INDEX idx_absences_date ON absences (date_abs);

CREATE TABLE retards (
    id        BIGSERIAL PRIMARY KEY,
    eleve_id  BIGINT      NOT NULL REFERENCES eleves(id) ON DELETE CASCADE,
    date_ret  DATE        NOT NULL,
    minutes   SMALLINT    NOT NULL CHECK (minutes BETWEEN 1 AND 240),
    motif     VARCHAR(300),
    cree_le   TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_retards_eleve ON retards (eleve_id, date_ret);

CREATE TABLE evenements_discipline (
    id           BIGSERIAL PRIMARY KEY,
    eleve_id     BIGINT      NOT NULL REFERENCES eleves(id) ON DELETE CASCADE,
    type         VARCHAR(20) NOT NULL CHECK (type IN ('SANCTION','RECOMPENSE','ENCOURAGEMENT','OBSERVATION')),
    categorie    VARCHAR(60),
    description  VARCHAR(500) NOT NULL,
    date_evt     DATE        NOT NULL,
    cree_par     BIGINT      REFERENCES utilisateurs(id),
    cree_le      TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_discipline_eleve ON evenements_discipline (eleve_id, date_evt);

CREATE TABLE cahier_texte (
    id              BIGSERIAL PRIMARY KEY,
    enseignement_id BIGINT      NOT NULL REFERENCES enseignements(id) ON DELETE CASCADE,
    periode_id      BIGINT      NOT NULL REFERENCES periodes(id),
    date_seance     DATE        NOT NULL,
    contenu         TEXT        NOT NULL,
    devoirs         TEXT,
    cree_le         TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (enseignement_id, periode_id, date_seance)
);

-- ============ Finance ============
CREATE TABLE frais_scolarite (
    id        BIGSERIAL PRIMARY KEY,
    eleve_id  BIGINT        NOT NULL REFERENCES eleves(id) ON DELETE CASCADE,
    libelle   VARCHAR(120)  NOT NULL,
    montant   NUMERIC(10,2) NOT NULL CHECK (montant >= 0),
    monnaie   VARCHAR(3)    NOT NULL DEFAULT 'EUR',
    echeance  DATE          NOT NULL,
    statut    VARCHAR(20)   NOT NULL DEFAULT 'EN_ATTENTE' CHECK (statut IN ('EN_ATTENTE','PARTIEL','PAYE','ANNULE')),
    cree_le   TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX idx_frais_eleve ON frais_scolarite (eleve_id);

CREATE TABLE paiements (
    id             BIGSERIAL PRIMARY KEY,
    frais_id       BIGINT        NOT NULL REFERENCES frais_scolarite(id) ON DELETE CASCADE,
    montant        NUMERIC(10,2) NOT NULL CHECK (montant > 0),
    moyen          VARCHAR(20)   NOT NULL CHECK (moyen IN ('MOBILE_MONEY','VIREMENT','ESPECES','CARTE')),
    reference      VARCHAR(60),
    paye_le        TIMESTAMPTZ   NOT NULL DEFAULT now(),
    enregistre_par BIGINT        REFERENCES utilisateurs(id)
);
CREATE INDEX idx_paiements_frais ON paiements (frais_id);
CREATE INDEX idx_paiements_reference ON paiements (reference);

-- ============ Communication ============
CREATE TABLE annonces (
    id        BIGSERIAL PRIMARY KEY,
    auteur_id BIGINT       NOT NULL REFERENCES utilisateurs(id),
    titre     VARCHAR(150) NOT NULL,
    corps     TEXT         NOT NULL,
    cibles    VARCHAR(120) NOT NULL DEFAULT 'TOUS',
    publie_le TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE notifications (
    id            BIGSERIAL PRIMARY KEY,
    utilisateur_id BIGINT      NOT NULL REFERENCES utilisateurs(id) ON DELETE CASCADE,
    titre         VARCHAR(150) NOT NULL,
    corps         VARCHAR(500) NOT NULL,
    canal         VARCHAR(12)  NOT NULL DEFAULT 'APP' CHECK (canal IN ('APP','EMAIL','SMS','WHATSAPP','PUSH')),
    lien          VARCHAR(200),
    lu            BOOLEAN      NOT NULL DEFAULT FALSE,
    cree_le       TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_notifications_destinataire ON notifications (utilisateur_id, lu);

-- ============ Vie de l'eleve ============
CREATE TABLE badges (
    id          BIGSERIAL PRIMARY KEY,
    code        VARCHAR(40)  NOT NULL UNIQUE,
    libelle     VARCHAR(80)  NOT NULL,
    description VARCHAR(300),
    icone       VARCHAR(40)
);

CREATE TABLE eleve_badges (
    eleve_id  BIGINT      NOT NULL REFERENCES eleves(id) ON DELETE CASCADE,
    badge_id  BIGINT      NOT NULL REFERENCES badges(id) ON DELETE CASCADE,
    obtenu_le TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (eleve_id, badge_id)
);

CREATE TABLE objectifs_eleve (
    id          BIGSERIAL PRIMARY KEY,
    eleve_id    BIGINT        NOT NULL REFERENCES eleves(id) ON DELETE CASCADE,
    periode_id  BIGINT        NOT NULL REFERENCES periodes(id),
    libelle     VARCHAR(150)  NOT NULL,
    cible       NUMERIC(4,2),
    progression SMALLINT      NOT NULL DEFAULT 0 CHECK (progression BETWEEN 0 AND 100),
    cree_le     TIMESTAMPTZ   NOT NULL DEFAULT now()
);

-- ============ Guardian AI ============
CREATE TABLE alertes (
    id         BIGSERIAL PRIMARY KEY,
    eleve_id   BIGINT       NOT NULL REFERENCES eleves(id) ON DELETE CASCADE,
    periode_id BIGINT       NOT NULL REFERENCES periodes(id),
    type       VARCHAR(30)  NOT NULL CHECK (type IN ('BAISSE_RESULTATS','ABSENCES','DECROCHAGE','ECHEC','COMPORTEMENT')),
    gravite    VARCHAR(10)  NOT NULL CHECK (gravite IN ('INFO','VEILLE','CRITIQUE')),
    score      SMALLINT     NOT NULL CHECK (score BETWEEN 0 AND 100),
    details    VARCHAR(600),
    statut     VARCHAR(12)  NOT NULL DEFAULT 'OUVERTE' CHECK (statut IN ('OUVERTE','VUE','TRAITEE')),
    cree_le    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (eleve_id, periode_id, type)
);
CREATE INDEX idx_alertes_statut ON alertes (statut, gravite);

CREATE TABLE scores_guardian (
    id          BIGSERIAL PRIMARY KEY,
    eleve_id    BIGINT      NOT NULL REFERENCES eleves(id) ON DELETE CASCADE,
    periode_id  BIGINT      NOT NULL REFERENCES periodes(id),
    risque      SMALLINT    NOT NULL CHECK (risque BETWEEN 0 AND 100),
    engagement  SMALLINT    NOT NULL CHECK (engagement BETWEEN 0 AND 100),
    progression SMALLINT    NOT NULL CHECK (progression BETWEEN 0 AND 100),
    calcule_le  TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (eleve_id, periode_id)
);

-- ============ Deliberation ============
CREATE TABLE deliberations (
    id                 BIGSERIAL PRIMARY KEY,
    classe_id          BIGINT        NOT NULL REFERENCES classes(id),
    periode_id         BIGINT        NOT NULL REFERENCES periodes(id),
    statut             VARCHAR(10)   NOT NULL DEFAULT 'SIMULE' CHECK (statut IN ('SIMULE','VALIDE')),
    seuil_admission    NUMERIC(3,2)  NOT NULL DEFAULT 10.00 CHECK (seuil_admission >= 0 AND seuil_admission <= 20),
    seuil_redoublement NUMERIC(3,2)  NOT NULL DEFAULT 8.00,
    seuil_exclusion    NUMERIC(3,2)  NOT NULL DEFAULT 6.00,
    validee_par        BIGINT        REFERENCES utilisateurs(id),
    validee_le         TIMESTAMPTZ,
    cree_le            TIMESTAMPTZ   NOT NULL DEFAULT now(),
    UNIQUE (classe_id, periode_id)
);

CREATE TABLE resultats_deliberation (
    id              BIGSERIAL PRIMARY KEY,
    deliberation_id BIGINT        NOT NULL REFERENCES deliberations(id) ON DELETE CASCADE,
    eleve_id        BIGINT        NOT NULL REFERENCES eleves(id),
    moyenne         NUMERIC(4,2)  NOT NULL,
    rang            SMALLINT      NOT NULL CHECK (rang >= 1),
    credits_obtenus SMALLINT      NOT NULL DEFAULT 0 CHECK (credits_obtenus >= 0),
    credits_total   SMALLINT      NOT NULL DEFAULT 0 CHECK (credits_total >= 0),
    mention         VARCHAR(20)   NOT NULL,
    decision        VARCHAR(20)   NOT NULL CHECK (decision IN ('ADIS','REDOUBLANT','AJOURNE','EXCLU')),
    observation     VARCHAR(400),
    conseil_ia      VARCHAR(400),
    UNIQUE (deliberation_id, eleve_id)
);
CREATE INDEX idx_resultats_deliberation ON resultats_deliberation (deliberation_id, rang);
