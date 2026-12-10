"""Étape T (Transform) : valider et nettoyer les lignes brutes avant de les stocker.

Cette étape ne touche ni au réseau ni à la base : elle prend une liste et
renvoie une liste. C'est ce qui la rend facile à tester.
"""
import logging
from datetime import datetime

logger = logging.getLogger(__name__)

# Colonnes de production : peuvent être absentes (None), mais jamais négatives.
PRODUCTION_FIELDS = [
    "nucleaire", "eolien", "solaire", "hydraulique",
    "gaz", "fioul", "charbon", "bioenergies",
]
ALL_FIELDS = ["date_heure", "consommation", *PRODUCTION_FIELDS, "taux_co2"]


class InvalidRow(ValueError):
    """Ligne rejetée, avec la raison du rejet."""


def _to_int(value, field: str, required: bool = False) -> int | None:
    if value is None:
        if required:
            raise InvalidRow(f"{field} manquant")
        return None
    try:
        number = int(value)
    except (TypeError, ValueError):
        raise InvalidRow(f"{field} n'est pas un nombre : {value!r}")
    if number < 0:
        raise InvalidRow(f"{field} négatif : {number}")
    return number


def clean_row(raw: dict) -> dict:
    """Valide une ligne brute et renvoie une ligne propre. Lève InvalidRow sinon."""
    date_str = raw.get("date_heure")
    if not date_str:
        raise InvalidRow("date_heure manquante")
    try:
        date_heure = datetime.fromisoformat(date_str)
    except (TypeError, ValueError):
        raise InvalidRow(f"date_heure invalide : {date_str!r}")
    if date_heure.tzinfo is None:
        raise InvalidRow(f"date_heure sans fuseau horaire : {date_str!r}")

    row = {"date_heure": date_heure}
    row["consommation"] = _to_int(raw.get("consommation"), "consommation", required=True)
    for field in PRODUCTION_FIELDS:
        row[field] = _to_int(raw.get(field), field)
    row["taux_co2"] = _to_int(raw.get("taux_co2"), "taux_co2")
    return row


def transform(records: list[dict]) -> tuple[list[dict], list[tuple[dict, str]]]:
    """Sépare les lignes valides des lignes rejetées.

    Renvoie (lignes_propres, rejets) où chaque rejet est (ligne_brute, raison).
    Les doublons de date_heure sont rejetés : seule la première occurrence est gardée.
    """
    clean: list[dict] = []
    rejected: list[tuple[dict, str]] = []
    seen_dates = set()

    for raw in records:
        try:
            row = clean_row(raw)
        except InvalidRow as error:
            rejected.append((raw, str(error)))
            continue
        if row["date_heure"] in seen_dates:
            rejected.append((raw, "doublon de date_heure"))
            continue
        seen_dates.add(row["date_heure"])
        clean.append(row)

    logger.info("%d lignes valides, %d rejetées", len(clean), len(rejected))
    for raw, reason in rejected[:5]:  # on n'affiche que les premiers pour ne pas noyer les logs
        logger.warning("Rejet (%s) : %s", reason, raw)
    return clean, rejected
