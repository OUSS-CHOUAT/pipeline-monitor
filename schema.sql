-- Données éCO2mix nationales (source : Open Data Réseaux-Énergies, jeu "eco2mix-national-tr").
-- Une ligne toutes les 15 minutes. Puissances en MW, taux de CO2 en g/kWh.
CREATE TABLE IF NOT EXISTS energy_data (
    date_heure   TIMESTAMPTZ PRIMARY KEY,
    consommation INTEGER NOT NULL,
    nucleaire    INTEGER,
    eolien       INTEGER,
    solaire      INTEGER,
    hydraulique  INTEGER,
    gaz          INTEGER,
    fioul        INTEGER,
    charbon      INTEGER,
    bioenergies  INTEGER,
    taux_co2     INTEGER
);

-- Journal des exécutions du pipeline : une ligne par lancement.
CREATE TABLE IF NOT EXISTS pipeline_runs (
    id            INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    started_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    finished_at   TIMESTAMPTZ,
    status        TEXT NOT NULL CHECK (status IN ('running', 'success', 'failed')),
    rows_extracted INTEGER,
    rows_loaded   INTEGER,
    rows_rejected INTEGER,
    error_message TEXT
);
