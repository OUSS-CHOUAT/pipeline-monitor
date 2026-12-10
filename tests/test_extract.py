"""Tests de l'étape Extract : on remplace l'appel réseau par une fausse réponse."""
from datetime import datetime, timezone

import pytest
import requests

import extract as extract_module
from extract import build_params, extract


class FakeResponse:
    def __init__(self, payload, status_code=200):
        self._payload = payload
        self.status_code = status_code

    def json(self):
        return self._payload

    def raise_for_status(self):
        if self.status_code >= 400:
            raise requests.HTTPError(f"HTTP {self.status_code}")


def test_params_sans_date_ne_filtre_que_les_lignes_mesurees():
    params = build_params()
    assert params["where"] == "consommation is not null"
    assert "date_heure" in params["select"]


def test_params_avec_date_ajoute_un_filtre():
    since = datetime(2026, 12, 9, 8, 0, tzinfo=timezone.utc)
    params = build_params(since)
    assert "date_heure >= '2026-12-09T08:00:00+00:00'" in params["where"]


def test_extract_renvoie_les_lignes(monkeypatch):
    payload = [{"date_heure": "2026-12-10T08:00:00+00:00", "consommation": 1}]
    monkeypatch.setattr(extract_module.requests, "get", lambda *a, **kw: FakeResponse(payload))
    assert extract() == payload


def test_extract_leve_une_erreur_si_http_500(monkeypatch):
    monkeypatch.setattr(extract_module.requests, "get",
                        lambda *a, **kw: FakeResponse({}, status_code=500))
    with pytest.raises(requests.HTTPError):
        extract()


def test_extract_leve_une_erreur_si_format_inattendu(monkeypatch):
    monkeypatch.setattr(extract_module.requests, "get",
                        lambda *a, **kw: FakeResponse({"error": "oops"}))
    with pytest.raises(ValueError, match="Réponse inattendue"):
        extract()
