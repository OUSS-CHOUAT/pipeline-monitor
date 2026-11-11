CREATE TABLE energy_data (
    date_heure TIMESTAMPTZ PRIMARY KEY,
    consommation INTEGER,
    gaz INTEGER,
    fioul INTEGER,
    nucleaire INTEGER,
    eolien INTEGER,
    solaire INTEGER,
    hydraulique INTEGER,
    taux_co2 INTEGER

);

CREATE TABLE pipeline_runs (
    id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    started_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    status TEXT NOT NULL CHECK (status IN('success', 'failed')),
    rows_loaded INTEGER,
    rows_rejected INTEGER,
    error_message TEXT
    
);