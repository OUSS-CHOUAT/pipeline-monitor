"""Étape E (Extract) : récupérer les données éCO2mix depuis l'API Open Data Réseaux-Énergies."""
import logging
from datetime import datetime

import requests

logger = logging.getLogger(__name__)

# Point d'accès "export" : renvoie toutes les lignes en une seule requête (pas de pagination).
API_URL = (
    "https://odre.opendatasoft.com/api/explore/v2.1/catalog/datasets/"
    "eco2mix-national-tr/exports/json"
)

FIELDS = [
    "date_heure", "consommation", "nucleaire", "eolien", "solaire",
    "hydraulique", "gaz", "fioul", "charbon", "bioenergies", "taux_co2",
]

TIMEOUT_SECONDS = 60


def build_params(since: datetime | None = None) -> dict:
    """Construit les paramètres de la requête.

    On ne demande que les lignes déjà mesurées (consommation non nulle) : le jeu
    de données contient aussi des lignes futures qui n'ont que des prévisions.
    """
    where = "consommation is not null"
    if since is not None:
        where += f" and date_heure >= '{since.isoformat()}'"
    return {
        "select": ",".join(FIELDS),
        "where": where,
        "order_by": "date_heure",
    }


def extract(since: datetime | None = None) -> list[dict]:
    """Télécharge les lignes éCO2mix (toutes, ou depuis `since`) et les renvoie brutes."""
    params = build_params(since)
    logger.info("Extraction depuis l'API (since=%s)", since)
    response = requests.get(API_URL, params=params, timeout=TIMEOUT_SECONDS)
    response.raise_for_status()  # lève une erreur si le code HTTP est 4xx ou 5xx
    records = response.json()
    if not isinstance(records, list):
        raise ValueError(f"Réponse inattendue de l'API : {type(records).__name__}")
    logger.info("%d lignes extraites", len(records))
    return records
