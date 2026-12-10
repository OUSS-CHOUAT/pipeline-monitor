"""Étape L (Load) : enregistrer les lignes propres dans PostgreSQL."""
import logging
from datetime import datetime

import psycopg

from transform import ALL_FIELDS

logger = logging.getLogger(__name__)

# "Upsert" : on insère la ligne, et si cette date_heure existe déjà on la met à jour.
# Relancer le pipeline sur la même période ne crée donc jamais de doublon.
_columns = ", ".join(ALL_FIELDS)
_placeholders = ", ".join(f"%({field})s" for field in ALL_FIELDS)
_updates = ", ".join(f"{field} = EXCLUDED.{field}" for field in ALL_FIELDS if field != "date_heure")

UPSERT_SQL = f"""
    INSERT INTO energy_data ({_columns})
    VALUES ({_placeholders})
    ON CONFLICT (date_heure) DO UPDATE SET {_updates}
"""


def load(conn: psycopg.Connection, rows: list[dict]) -> int:
    """Insère ou met à jour les lignes. Renvoie le nombre de lignes traitées."""
    if not rows:
        logger.info("Rien à charger")
        return 0
    with conn.cursor() as cur:
        cur.executemany(UPSERT_SQL, rows)
    logger.info("%d lignes chargées dans energy_data", len(rows))
    return len(rows)


def get_last_date(conn: psycopg.Connection) -> datetime | None:
    """Date de la ligne la plus récente déjà en base (None si la table est vide)."""
    return conn.execute("SELECT MAX(date_heure) FROM energy_data").fetchone()[0]
