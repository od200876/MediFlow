-- MediFlow : schéma initial (Phase 2) - patients, constantes vitales, allergies, journal d'audit.
-- Les contraintes de la base reprennent les règles du domaine : la base protège les données
-- même si l'application a un défaut.

CREATE TABLE patient (
    id                      UUID PRIMARY KEY,
    type_dossier            VARCHAR(12)  NOT NULL
                            CHECK (type_dossier IN ('IDENTIFIE', 'TEMPORAIRE')),
    nom                     VARCHAR(100) NOT NULL CHECK (length(trim(nom)) > 0),
    prenom                  VARCHAR(100) NOT NULL CHECK (length(trim(prenom)) > 0),
    date_naissance          DATE,
    identifiant_temporaire  VARCHAR(40) UNIQUE,
    niveau_ccmu             SMALLINT CHECK (niveau_ccmu BETWEEN 1 AND 5),
    cree_le                 TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_patient_temporaire
        CHECK ((type_dossier = 'TEMPORAIRE') = (identifiant_temporaire IS NOT NULL))
);

CREATE TABLE constantes_vitales (
    id                   BIGSERIAL PRIMARY KEY,
    patient_id           UUID         NOT NULL REFERENCES patient (id) ON DELETE CASCADE,
    frequence_cardiaque  SMALLINT     NOT NULL CHECK (frequence_cardiaque BETWEEN 0 AND 300),
    tension_systolique   SMALLINT     NOT NULL CHECK (tension_systolique BETWEEN 0 AND 300),
    saturation_o2        SMALLINT     NOT NULL CHECK (saturation_o2 BETWEEN 0 AND 100),
    temperature          NUMERIC(5,2) NOT NULL CHECK (temperature BETWEEN 25 AND 45),
    horodatage           TIMESTAMPTZ  NOT NULL
);
CREATE INDEX ix_constantes_patient ON constantes_vitales (patient_id, horodatage);

CREATE TABLE allergie (
    id          BIGSERIAL PRIMARY KEY,
    patient_id  UUID         NOT NULL REFERENCES patient (id) ON DELETE CASCADE,
    substance   VARCHAR(120) NOT NULL CHECK (length(trim(substance)) > 0),
    gravite     VARCHAR(10)  NOT NULL CHECK (gravite IN ('LEGERE', 'MODEREE', 'SEVERE')),
    UNIQUE (patient_id, substance)
);

-- Journal d'audit : en ajout seul. Toute modification ou suppression est refusée par la base.
CREATE TABLE journal_audit (
    id          BIGSERIAL PRIMARY KEY,
    acteur      VARCHAR(100) NOT NULL,
    action      VARCHAR(60)  NOT NULL,
    objet       VARCHAR(255) NOT NULL,
    horodatage  TIMESTAMPTZ  NOT NULL
);
CREATE INDEX ix_audit_horodatage ON journal_audit (horodatage);

CREATE FUNCTION interdire_modification_audit() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'Le journal d''audit est en ajout seul';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_audit_lignes_immuables
    BEFORE UPDATE OR DELETE ON journal_audit
    FOR EACH ROW EXECUTE FUNCTION interdire_modification_audit();

CREATE TRIGGER trg_audit_pas_de_vidage
    BEFORE TRUNCATE ON journal_audit
    FOR EACH STATEMENT EXECUTE FUNCTION interdire_modification_audit();
