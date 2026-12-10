"""Chef d'orchestre : lance Extract -> Transform -> Load et note le résultat dans pipeline_runs.

Usage :
    python run_pipeline.py          # mise à jour incrémentale (depuis la dernière date en base)
    python run_pipeline.py --full   # recharge tout l'historique disponible
"""
import argparse
import logging
import sys
from datetime import timedelta

from db import get_connection
from extract import extract
from load import get_last_date, load
from transform import transform

logger = logging.getLogger("pipeline")

# Les données "temps réel" peuvent être corrigées par RTE quelques heures après coup :
# on récupère donc à nouveau la dernière journée à chaque exécution.
OVERLAP = timedelta(days=1)


def start_run(conn) -> int:
    """Crée la ligne du journal avant de commencer, et renvoie son id."""
    run_id = conn.execute(
        "INSERT INTO pipeline_runs (status) VALUES ('running') RETURNING id"
    ).fetchone()[0]
    conn.commit()  # commit immédiat : la trace existe même si le pipeline plante ensuite
    return run_id


def finish_run(conn, run_id: int, status: str, extracted=None, loaded=None,
               rejected=None, error=None) -> None:
    conn.execute(
        """
        UPDATE pipeline_runs
        SET finished_at = NOW(), status = %s, rows_extracted = %s,
            rows_loaded = %s, rows_rejected = %s, error_message = %s
        WHERE id = %s
        """,
        (status, extracted, loaded, rejected, error, run_id),
    )
    conn.commit()


def run(full: bool = False) -> bool:
    """Exécute le pipeline une fois. Renvoie True si tout s'est bien passé."""
    # Deux connexions : une pour les données (annulée en cas d'erreur),
    # une pour le journal (toujours enregistré).
    with get_connection() as log_conn, get_connection() as data_conn:
        run_id = start_run(log_conn)
        logger.info("Début de l'exécution n°%d", run_id)
        extracted = loaded = rejected_count = None
        try:
            last_date = None if full else get_last_date(data_conn)
            since = last_date - OVERLAP if last_date else None

            records = extract(since)
            extracted = len(records)

            rows, rejected = transform(records)
            rejected_count = len(rejected)

            loaded = load(data_conn, rows)
            data_conn.commit()
        except Exception as error:
            data_conn.rollback()  # aucune donnée à moitié chargée
            logger.exception("Échec de l'exécution n°%d", run_id)
            finish_run(log_conn, run_id, "failed", extracted, loaded, rejected_count,
                       f"{type(error).__name__}: {error}")
            return False

        finish_run(log_conn, run_id, "success", extracted, loaded, rejected_count)
        logger.info("Exécution n°%d réussie : %d extraites, %d chargées, %d rejetées",
                    run_id, extracted, loaded, rejected_count)
        return True


def main() -> None:
    parser = argparse.ArgumentParser(description="Pipeline éCO2mix -> PostgreSQL")
    parser.add_argument("--full", action="store_true", help="recharger tout l'historique")
    args = parser.parse_args()

    logging.basicConfig(
        level=logging.INFO,
        format="%(asctime)s %(levelname)-7s %(name)s : %(message)s",
    )
    ok = run(full=args.full)
    sys.exit(0 if ok else 1)  # code de sortie lisible par un planificateur ou une CI


if __name__ == "__main__":
    main()
