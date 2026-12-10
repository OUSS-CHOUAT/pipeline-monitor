"""Tests de l'étape Transform : aucune base ni réseau nécessaire."""
from datetime import datetime, timezone

import pytest

from transform import InvalidRow, clean_row, transform


def make_raw(**overrides) -> dict:
    """Une ligne brute valide, telle que l'API la renvoie, modifiable au besoin."""
    raw = {
        "date_heure": "2026-12-10T08:00:00+00:00",
        "consommation": 69070,
        "nucleaire": 49659,
        "eolien": 13494,
        "solaire": 822,
        "hydraulique": 5419,
        "gaz": 5320,
        "fioul": 46,
        "charbon": 0,
        "bioenergies": 994,
        "taux_co2": 37,
    }
    raw.update(overrides)
    return raw


def test_ligne_valide_est_convertie():
    row = clean_row(make_raw())
    assert row["date_heure"] == datetime(2026, 12, 10, 8, 0, tzinfo=timezone.utc)
    assert row["consommation"] == 69070
    assert row["taux_co2"] == 37


def test_valeur_de_production_absente_est_acceptee():
    row = clean_row(make_raw(charbon=None))
    assert row["charbon"] is None


def test_nombre_en_texte_est_converti():
    row = clean_row(make_raw(consommation="69070"))
    assert row["consommation"] == 69070


@pytest.mark.parametrize(
    "overrides, raison",
    [
        ({"consommation": None}, "consommation manquant"),
        ({"date_heure": None}, "date_heure manquante"),
        ({"date_heure": "pas une date"}, "date_heure invalide"),
        ({"date_heure": "2026-12-10T08:00:00"}, "sans fuseau horaire"),
        ({"nucleaire": -5}, "nucleaire négatif"),
        ({"solaire": "abc"}, "solaire n'est pas un nombre"),
    ],
)
def test_ligne_invalide_est_rejetee(overrides, raison):
    with pytest.raises(InvalidRow, match=raison):
        clean_row(make_raw(**overrides))


def test_transform_separe_valides_et_rejets():
    records = [
        make_raw(),
        make_raw(date_heure="2026-12-10T08:15:00+00:00", consommation=None),
        make_raw(date_heure="2026-12-10T08:30:00+00:00"),
    ]
    clean, rejected = transform(records)
    assert len(clean) == 2
    assert len(rejected) == 1
    assert rejected[0][1] == "consommation manquant"


def test_transform_rejette_les_doublons():
    clean, rejected = transform([make_raw(), make_raw()])
    assert len(clean) == 1
    assert rejected[0][1] == "doublon de date_heure"


def test_transform_liste_vide():
    assert transform([]) == ([], [])
