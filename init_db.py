"""Crée les tables de la base à partir de schema.sql (peut être relancé sans erreur)."""
from pathlib import Path

from db import get_connection

SCHEMA_PATH = Path(__file__).parent / "schema.sql"


def init_db():
    sql = SCHEMA_PATH.read_text(encoding="utf-8")
    with get_connection() as conn:
        conn.execute(sql)
    print("Tables prêtes.")


if __name__ == "__main__":
    init_db()
