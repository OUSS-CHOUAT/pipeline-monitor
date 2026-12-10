# pipeline-monitor

[![CI](https://github.com/OUSS-CHOUAT/pipeline-monitor/actions/workflows/ci.yml/badge.svg)](https://github.com/OUSS-CHOUAT/pipeline-monitor/actions/workflows/ci.yml)

Outil de collecte et de **suivi d'un pipeline de données**. Il récupère les données publiques
de production et de consommation d'électricité en France
([éCO2mix de RTE](https://odre.opendatasoft.com/explore/dataset/eco2mix-national-tr/),
via Open Data Réseaux-Énergies), les valide, les stocke dans PostgreSQL, puis permet de surveiller
chaque exécution : date, statut, lignes chargées, lignes rejetées et erreurs.

C'est une version miniature d'un outil interne de supervision de flux de données.

![Tableau de bord](docs/dashboard.png)

## Architecture

```mermaid
flowchart LR
    A[API Open Data<br>éCO2mix] -->|extract.py| B[transform.py<br>validation]
    B -->|load.py| C[(PostgreSQL<br>energy_data<br>pipeline_runs)]
    C --> D[API REST<br>Spring Boot]
    D -->|JSON| E[Tableau de bord<br>HTML + Chart.js]
```

| Partie | Technologies | Rôle |
|---|---|---|
| Pipeline ETL | Python 3.12, requests, psycopg 3 | Extraire, valider et charger les données, et tenir le journal des exécutions |
| Base de données | PostgreSQL 17 | `energy_data` (mesures toutes les 15 min) et `pipeline_runs` (journal) |
| API REST | Java 21, Spring Boot 4, Spring Data JPA | Exposer les données et l'état de santé du pipeline |
| Tableau de bord | HTML, CSS, JavaScript, Chart.js | Afficher l'état, les chiffres clés, les graphiques et le journal |
| Qualité | pytest, JUnit 5, Mockito, GitHub Actions | Tests unitaires, test d'intégration et CI |

## Fonctionnement du pipeline

`run_pipeline.py` enchaîne trois étapes et enregistre le résultat dans `pipeline_runs`.

1. **Extract** : télécharge les mesures depuis l'API Open Data, en une seule requête. On ignore les
   lignes futures, qui ne contiennent que des prévisions. En mode incrémental, seule la dernière journée
   est reprise, car RTE corrige parfois les données temps réel après coup.
2. **Transform** : valide chaque ligne (date avec fuseau horaire, consommation présente, valeurs
   numériques et positives, pas de doublon). Les lignes invalides sont **rejetées et comptées**, avec
   la raison du rejet.
3. **Load** : fait un *upsert* (`INSERT … ON CONFLICT DO UPDATE`), donc relancer le pipeline ne crée
   jamais de doublon.

L'exécution est d'abord enregistrée avec le statut `running` sur une connexion séparée, puis marquée
`success` ou `failed`. En cas d'erreur, les données sont annulées (rollback) mais la trace de l'échec
reste dans le journal.

## API REST

| Méthode | Route | Description |
|---|---|---|
| GET | `/api/status` | État de santé : `OK`, `WARNING` (données trop anciennes), `KO` (dernière exécution en échec) ou `UNKNOWN` |
| GET | `/api/runs?limit=20` | Dernières exécutions (1 à 100) |
| GET | `/api/runs/{id}` | Détail d'une exécution (404 si inconnue) |
| GET | `/api/energy?from=…&to=…` | Mesures sur une période (ISO 8601, 31 jours maximum, 24 h par défaut) |
| GET | `/api/energy/latest` | Mesure la plus récente |

Les erreurs sont renvoyées au format standard *Problem Details* (RFC 9457).

## Installation

Prérequis : Python 3.12, Java 21 et PostgreSQL. Maven est fourni par le wrapper `mvnw`.

```bash
# 1. Configuration : copier le modèle puis renseigner les identifiants PostgreSQL
cp .env.example .env

# 2. Pipeline Python
python -m venv .venv
.venv\Scripts\activate          # Windows (Linux/macOS : source .venv/bin/activate)
pip install -r requirements.txt
python init_db.py               # crée les tables (peut être relancé sans risque)
python run_pipeline.py --full   # premier chargement : tout l'historique disponible
python run_pipeline.py          # ensuite : mise à jour incrémentale

# 3. API + tableau de bord (utilise le même fichier .env)
cd api
./mvnw spring-boot:run          # Windows : .\mvnw.cmd spring-boot:run
```

Le tableau de bord est ensuite disponible sur <http://localhost:8080>.

### Exécution automatique

Pour lancer le pipeline toutes les heures sous Windows (Planificateur de tâches) :

```bat
schtasks /create /tn "pipeline-monitor" /sc hourly /tr "C:\chemin\vers\pipeline_monitor\.venv\Scripts\python.exe C:\chemin\vers\pipeline_monitor\run_pipeline.py"
```

Sous Linux, l'équivalent est une ligne `cron`. Le script renvoie le code de sortie `1` en cas d'échec,
pour que le planificateur puisse le détecter.

## Tests

```bash
pytest                    # pipeline Python : validation et extraction (sans réseau ni base)
cd api && ./mvnw test     # API : service et contrôleurs (JUnit 5, Mockito, MockMvc)
```

La CI GitHub Actions ([ci.yml](.github/workflows/ci.yml)) lance ces tests à chaque push, puis un
**test d'intégration**. Ce test crée les tables avec `schema.sql` sur un vrai PostgreSQL, puis démarre
l'API, qui vérifie au démarrage que ses entités Java correspondent aux tables. Une modification du schéma
côté Python qui casserait l'API est ainsi détectée automatiquement.

## Structure

```
├── extract.py, transform.py, load.py   # les trois étapes ETL
├── run_pipeline.py                     # orchestration + journal des exécutions
├── db.py, init_db.py, schema.sql       # connexion et création des tables
├── tests/                              # tests pytest
├── api/                                # API Spring Boot
│   └── src/main/
│       ├── java/.../model, repository, service, web
│       └── resources/static/           # tableau de bord (HTML, CSS, JS)
└── .github/workflows/ci.yml            # intégration continue
```

## Pistes d'amélioration

- Tableau de bord en Angular
- Alertes (e-mail) quand le statut passe à `KO`
- Conteneurisation avec Docker Compose (PostgreSQL + API + pipeline)
