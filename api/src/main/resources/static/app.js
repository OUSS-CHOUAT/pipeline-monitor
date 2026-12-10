// Tableau de bord : interroge l'API REST (même serveur) et remplit la page.

const REFRESH_MS = 5 * 60 * 1000;

// Sources affichées sur le graphique de production, dans un ordre fixe.
// Les couleurs suivent cet ordre (palette testée pour les daltoniens) :
// une source garde toujours la même couleur.
const SOURCES = [
  { key: "nucleaire",   label: "Nucléaire",   color: "#257de0" },
  { key: "eolien",      label: "Éolien",      color: "#f47230" },
  { key: "hydraulique", label: "Hydraulique", color: "#00b894" },
  { key: "solaire",     label: "Solaire",     color: "#f2a600" },
  { key: "fossiles",    label: "Fossiles (gaz, fioul, charbon)", color: "#ee7fac" },
  { key: "bioenergies", label: "Bioénergies", color: "#008a17" },
];
const INK = "#191919";
const INK_SECONDARY = "#666666";
const GRID = "#e7e7e7";

const numberFr = new Intl.NumberFormat("fr-FR");
const dateTimeFr = new Intl.DateTimeFormat("fr-FR", { dateStyle: "short", timeStyle: "short" });
const timeFr = new Intl.DateTimeFormat("fr-FR", { hour: "2-digit", minute: "2-digit" });
const dayTimeFr = new Intl.DateTimeFormat("fr-FR", { day: "2-digit", month: "2-digit", hour: "2-digit", minute: "2-digit" });

let rangeHours = 24;
let latestDataAt = null;
let productionChart = null;
let co2Chart = null;

// ---------- Appels à l'API ----------

async function getJson(url) {
  const response = await fetch(url);
  if (!response.ok) {
    throw new Error(`${url} : HTTP ${response.status}`);
  }
  return response.json();
}

// ---------- Petites fonctions d'affichage ----------

function formatAgo(date) {
  const minutes = Math.round((Date.now() - date.getTime()) / 60000);
  if (minutes < 1) return "à l'instant";
  if (minutes < 60) return `il y a ${minutes} min`;
  const hours = Math.round(minutes / 60);
  if (hours < 48) return `il y a ${hours} h`;
  return `il y a ${Math.round(hours / 24)} jours`;
}

function formatDuration(run) {
  if (!run.finishedAt) return "–";
  const seconds = (new Date(run.finishedAt) - new Date(run.startedAt)) / 1000;
  return `${seconds.toFixed(1).replace(".", ",")} s`;
}

function formatNumber(value) {
  return value === null || value === undefined ? "–" : numberFr.format(value);
}

function setText(id, text) {
  document.getElementById(id).textContent = text;
}

// Crée une cellule de tableau avec textContent (jamais innerHTML : un message
// d'erreur venant de la base ne doit pas pouvoir injecter du HTML).
function cell(text, className) {
  const td = document.createElement("td");
  td.textContent = text;
  if (className) td.className = className;
  return td;
}

// ---------- 1. État + chiffres clés ----------

const STATUS_LABELS = {
  OK: ["status-ok", "Tout fonctionne"],
  WARNING: ["status-warning", "Attention"],
  KO: ["status-ko", "En échec"],
  UNKNOWN: ["status-unknown", "Inconnu"],
};

function renderStatus(status) {
  const [cssClass, label] = STATUS_LABELS[status.health] ?? STATUS_LABELS.UNKNOWN;
  const box = document.getElementById("status");
  box.className = `status ${cssClass}`;
  box.querySelector(".status-label").textContent = label;
  box.querySelector(".status-message").textContent = status.health === "OK" ? "" : status.message;

  setText("tile-rows", formatNumber(status.dataRows));
  if (status.lastSuccessAt) {
    const date = new Date(status.lastSuccessAt);
    setText("tile-last-success", dateTimeFr.format(date));
    setText("tile-last-success-ago", formatAgo(date));
  }
  latestDataAt = status.latestDataAt ? new Date(status.latestDataAt) : null;
}

function renderLatest(latest) {
  setText("tile-conso", `${formatNumber(latest.consommation)} MW`);
  setText("tile-conso-date", `mesure du ${dateTimeFr.format(new Date(latest.dateHeure))}`);
  setText("tile-co2", `${formatNumber(latest.tauxCo2)} g/kWh`);
}

// ---------- 2. Journal des exécutions ----------

function renderRuns(runs) {
  const body = document.getElementById("runs-body");
  body.replaceChildren();
  if (runs.length === 0) {
    const tr = document.createElement("tr");
    const td = cell("Aucune exécution pour l'instant.");
    td.colSpan = 8;
    tr.append(td);
    body.append(tr);
    return;
  }
  for (const run of runs) {
    const tr = document.createElement("tr");
    const statusText = { success: "Réussie", failed: "Échec", running: "En cours" }[run.status] ?? run.status;
    tr.append(
      cell(run.id),
      cell(dateTimeFr.format(new Date(run.startedAt))),
      cell(formatDuration(run)),
      cell(statusText, `badge badge-${run.status}`),
      cell(formatNumber(run.rowsExtracted), "num"),
      cell(formatNumber(run.rowsLoaded), "num"),
      cell(formatNumber(run.rowsRejected), "num"),
      cell(run.errorMessage ?? "", "error"),
    );
    body.append(tr);
  }
}

// ---------- 3. Graphiques ----------

function withFossiles(row) {
  const parts = [row.gaz, row.fioul, row.charbon].filter((v) => v !== null);
  return { ...row, fossiles: parts.length ? parts.reduce((a, b) => a + b, 0) : null };
}

function axisLabel(date) {
  return rangeHours <= 24 ? timeFr.format(date) : dayTimeFr.format(date);
}

function commonOptions(yTitle) {
  return {
    responsive: true,
    maintainAspectRatio: false,
    animation: false,
    interaction: { mode: "index", intersect: false }, // l'infobulle suit la souris
    plugins: {
      legend: {
        position: "bottom",
        labels: { color: INK_SECONDARY, boxWidth: 12, boxHeight: 12, usePointStyle: true, pointStyle: "rect" },
      },
      tooltip: {
        callbacks: {
          label: (ctx) => `${ctx.dataset.label} : ${formatNumber(ctx.parsed.y)} ${yTitle}`,
        },
      },
    },
    scales: {
      x: {
        grid: { display: false },
        border: { color: "#c2c2c2" },
        ticks: { color: INK_SECONDARY, maxTicksLimit: 8, maxRotation: 0 },
      },
      y: {
        grid: { color: GRID },
        border: { display: false },
        ticks: { color: INK_SECONDARY, callback: (v) => numberFr.format(v) },
        title: { display: true, text: yTitle, color: INK_SECONDARY },
      },
    },
  };
}

function renderCharts(rows) {
  const labels = rows.map((r) => axisLabel(new Date(r.dateHeure)));

  const productionData = {
    labels,
    datasets: [
      // La consommation est une ligne par-dessus les surfaces (même unité : un seul axe).
      {
        type: "line",
        label: "Consommation",
        data: rows.map((r) => r.consommation),
        borderColor: INK,
        borderWidth: 2,
        pointRadius: 0,
        stack: "consommation",
        order: 0,
      },
      ...SOURCES.map((source, i) => ({
        type: "line",
        label: source.label,
        data: rows.map((r) => r[source.key]),
        backgroundColor: source.color,
        borderColor: "#ffffff", // fin liseré blanc entre deux surfaces empilées
        borderWidth: 1,
        pointRadius: 0,
        fill: i === 0 ? "origin" : "-1", // chaque surface remplit jusqu'à la précédente
        stack: "production",
        order: 1,
      })),
    ],
  };

  const co2Data = {
    labels,
    datasets: [{
      label: "Taux de CO2",
      data: rows.map((r) => r.tauxCo2),
      borderColor: INK,
      borderWidth: 2,
      pointRadius: 0,
    }],
  };

  if (!productionChart) {
    const prodOptions = commonOptions("MW");
    prodOptions.scales.y.stacked = true;
    prodOptions.scales.y.beginAtZero = true; // des surfaces empilées doivent partir de 0, sinon elles trompent
    productionChart = new Chart(document.getElementById("chart-production"), { type: "line", data: productionData, options: prodOptions });

    const co2Options = commonOptions("g/kWh");
    co2Options.plugins.legend.display = false; // une seule courbe : pas de légende
    co2Chart = new Chart(document.getElementById("chart-co2"), { type: "line", data: co2Data, options: co2Options });
  } else {
    productionChart.data = productionData;
    co2Chart.data = co2Data;
    productionChart.update();
    co2Chart.update();
  }
}

function renderDataTable(rows) {
  const body = document.getElementById("data-body");
  body.replaceChildren();
  // Du plus récent au plus ancien, une ligne par heure pour rester lisible.
  for (const r of [...rows].reverse()) {
    const date = new Date(r.dateHeure);
    if (date.getMinutes() !== 0) continue;
    const tr = document.createElement("tr");
    tr.append(
      cell(dateTimeFr.format(date)),
      cell(formatNumber(r.consommation), "num"),
      ...["nucleaire", "eolien", "hydraulique", "solaire", "fossiles", "bioenergies"]
        .map((key) => cell(formatNumber(r[key]), "num")),
      cell(formatNumber(r.tauxCo2), "num"),
    );
    body.append(tr);
  }
}

async function loadEnergy() {
  const boxes = document.querySelectorAll(".chart-box");
  boxes.forEach((b) => b.classList.add("loading")); // on garde l'ancien graphique, estompé
  try {
    let url = "/api/energy";
    if (latestDataAt) {
      const from = new Date(latestDataAt.getTime() - rangeHours * 3600 * 1000);
      url += `?from=${from.toISOString()}&to=${latestDataAt.toISOString()}`;
    }
    const rows = (await getJson(url)).map(withFossiles);
    renderCharts(rows);
    renderDataTable(rows);
  } finally {
    boxes.forEach((b) => b.classList.remove("loading"));
  }
}

// ---------- Chargement global ----------

async function refresh() {
  try {
    const [status, runs] = await Promise.all([getJson("/api/status"), getJson("/api/runs?limit=10")]);
    renderStatus(status);
    renderRuns(runs);
    if (status.dataRows > 0) {
      renderLatest(await getJson("/api/energy/latest"));
      await loadEnergy();
    }
    setText("refreshed-at", `Actualisé à ${timeFr.format(new Date())}`);
  } catch (error) {
    // L'API ne répond pas : on le dit clairement au lieu d'afficher une page vide.
    const box = document.getElementById("status");
    box.className = "status status-ko";
    box.querySelector(".status-label").textContent = "API injoignable";
    box.querySelector(".status-message").textContent = error.message;
  }
}

document.querySelectorAll(".toolbar button").forEach((button) => {
  button.addEventListener("click", () => {
    document.querySelectorAll(".toolbar button").forEach((b) => b.classList.remove("active"));
    button.classList.add("active");
    rangeHours = Number(button.dataset.range);
    loadEnergy();
  });
});

refresh();
setInterval(refresh, REFRESH_MS);
