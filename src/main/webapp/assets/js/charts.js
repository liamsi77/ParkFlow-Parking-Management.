/* ==========================================================================
   ParkFlow — graphiques (Chart.js, données injectées par le serveur)
   window.DASH est sérialisé depuis StatsService (JSON Gson).
   ========================================================================== */
(function () {
  'use strict';

  if (typeof Chart === 'undefined' || !window.DASH) return;

  var D = window.DASH;
  var FONT = "'Inter', system-ui, sans-serif";
  var GRID = 'rgba(148, 163, 184, .18)';
  var TICK = '#64748b';

  Chart.defaults.font.family = FONT;
  Chart.defaults.font.size = 12;
  Chart.defaults.color = TICK;
  Chart.defaults.plugins.legend.labels.usePointStyle = true;
  Chart.defaults.plugins.legend.labels.boxWidth = 8;
  Chart.defaults.plugins.legend.labels.padding = 16;
  Chart.defaults.plugins.tooltip.backgroundColor = '#0f172a';
  Chart.defaults.plugins.tooltip.padding = 11;
  Chart.defaults.plugins.tooltip.cornerRadius = 9;
  Chart.defaults.plugins.tooltip.titleFont = { weight: '700', size: 13 };

  var PALETTE = ['#4f46e5', '#10b981', '#f59e0b', '#f43f5e', '#0ea5e9', '#8b5cf6'];
  var STATUT_COLORS = {
    EN_ATTENTE: '#f59e0b', CONFIRMEE: '#4f46e5', EN_COURS: '#0ea5e9',
    TERMINEE: '#10b981', ANNULEE: '#f43f5e'
  };

  function el(id) { return document.getElementById(id); }

  function money(v) {
    return Number(v || 0).toLocaleString('fr-FR', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) + ' DH';
  }

  function gradient(ctx, color) {
    var g = ctx.createLinearGradient(0, 0, 0, 300);
    g.addColorStop(0, color + '59');
    g.addColorStop(1, color + '05');
    return g;
  }

  function baseCartesian() {
    return {
      responsive: true,
      maintainAspectRatio: false,
      interaction: { mode: 'index', intersect: false },
      plugins: { legend: { display: false } },
      scales: {
        x: { grid: { display: false }, ticks: { color: TICK, maxRotation: 0, autoSkipPadding: 12 } },
        y: { beginAtZero: true, grid: { color: GRID }, ticks: { color: TICK, callback: function (v) { return v; } } }
      }
    };
  }

  /* --------------------------- Courbe revenus 7j ------------------------- */
  if (el('chartJours') && D.revenueJours) {
    var ctxJ = el('chartJours').getContext('2d');
    new Chart(ctxJ, {
      type: 'line',
      data: {
        labels: D.revenueJours.labels,
        datasets: [{
          label: 'Revenus (DH)',
          data: D.revenueJours.values,
          borderColor: '#4f46e5',
          backgroundColor: gradient(ctxJ, '#4f46e5'),
          fill: true,
          tension: .38,
          borderWidth: 3,
          pointRadius: 4,
          pointBackgroundColor: '#fff',
          pointBorderWidth: 2.5,
          pointHoverRadius: 6
        }]
      },
      options: baseCartesian()
    });
  }

  /* ------------------------- Doughnut statuts ---------------------------- */
  if (el('chartStatuts') && D.statutsResa) {
    new Chart(el('chartStatuts'), {
      type: 'doughnut',
      data: {
        labels: D.statutsResa.map(function (s) { return s.libelle; }),
        datasets: [{
          data: D.statutsResa.map(function (s) { return s.count; }),
          backgroundColor: D.statutsResa.map(function (s) { return STATUT_COLORS[s.statut] || '#94a3b8'; }),
          borderWidth: 3,
          borderColor: '#fff',
          hoverOffset: 9
        }]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        cutout: '64%',
        plugins: {
          legend: { position: 'bottom' },
          tooltip: { callbacks: { label: function (c) { return ' ' + c.label + ' : ' + c.raw; } } }
        }
      }
    });
  }

  /* --------------------- Occupation par parking (barres) ------------------ */
  if (el('chartOccupation') && D.occupation && D.occupation.length) {
    new Chart(el('chartOccupation'), {
      type: 'bar',
      data: {
        labels: D.occupation.map(function (o) { return o.nom; }),
        datasets: [
          { label: 'Occupées', data: D.occupation.map(function (o) { return o.occupee; }), backgroundColor: '#4f46e5', borderRadius: 6, stack: 'a' },
          { label: 'Réservées', data: D.occupation.map(function (o) { return o.reservee; }), backgroundColor: '#f59e0b', borderRadius: 6, stack: 'a' },
          { label: 'Libres', data: D.occupation.map(function (o) { return o.libre; }), backgroundColor: '#10b981', borderRadius: 6, stack: 'a' },
          { label: 'Hors service', data: D.occupation.map(function (o) { return o.horsService; }), backgroundColor: '#f43f5e', borderRadius: 6, stack: 'a' }
        ]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: { legend: { position: 'bottom' } },
        scales: {
          x: { stacked: true, grid: { display: false }, ticks: { color: TICK } },
          y: { stacked: true, beginAtZero: true, grid: { color: GRID }, ticks: { color: TICK, precision: 0 } }
        }
      }
    });
  }

  /* --------------------------- Revenus mensuels -------------------------- */
  function revenusMensuels(canvasId) {
    var c = el(canvasId);
    if (!c || !D.revenueMensuel) return;
    var ctxM = c.getContext('2d');
    new Chart(ctxM, {
      type: 'bar',
      data: {
        labels: D.revenueMensuel.map(function (m) { return m.label; }),
        datasets: [{
          label: 'Revenus (DH)',
          data: D.revenueMensuel.map(function (m) { return m.value; }),
          backgroundColor: gradient(ctxM, '#10b981'),
          borderColor: '#10b981',
          borderWidth: 1.5,
          borderRadius: 8,
          maxBarThickness: 34
        }]
      },
      options: baseCartesian()
    });
  }
  revenusMensuels('chartMensuel');
  revenusMensuels('chartRevenue');

  /* ------------------------------ Top parkings --------------------------- */
  if (el('chartTop') && D.topParkings && D.topParkings.length) {
    var top = D.topParkings.slice().reverse();
    new Chart(el('chartTop'), {
      type: 'bar',
      data: {
        labels: top.map(function (t) { return t.nom; }),
        datasets: [{
          label: 'Revenus (DH)',
          data: top.map(function (t) { return t.value; }),
          backgroundColor: ['#c7d2fe', '#a5b4fc', '#818cf8', '#6366f1', '#4f46e5'],
          borderRadius: 7,
          maxBarThickness: 30
        }]
      },
      options: Object.assign(baseCartesian(), {
        indexAxis: 'y',
        plugins: { legend: { display: false } }
      })
    });
  }

  /* --------------------------- Modes de paiement ------------------------- */
  if (el('chartModes') && D.modesPaiement && D.modesPaiement.length) {
    new Chart(el('chartModes'), {
      type: 'polarArea',
      data: {
        labels: D.modesPaiement.map(function (m) { return m.libelle; }),
        datasets: [{
          data: D.modesPaiement.map(function (m) { return m.montant; }),
          backgroundColor: ['rgba(79,70,229,.72)', 'rgba(16,185,129,.72)', 'rgba(245,158,11,.72)'],
          borderWidth: 2,
          borderColor: '#fff'
        }]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: {
          legend: { position: 'bottom' },
          tooltip: { callbacks: { label: function (c) { return ' ' + c.label + ' : ' + money(c.raw); } } }
        },
        scales: { r: { grid: { color: GRID }, ticks: { backdropColor: 'transparent' } } }
      }
    });
  }

  /* ------------- Évolution (statistiques) : bascule 7j / 12m -------------- */
  var evo = el('chartEvo');
  if (evo) {
    var ctxE = evo.getContext('2d');
    var seriesJours = D.revenueJours
      ? { labels: D.revenueJours.labels, data: D.revenueJours.values }
      : null;
    var seriesMensuel = D.revenueMensuel
      ? { labels: D.revenueMensuel.map(function (m) { return m.label; }),
          data: D.revenueMensuel.map(function (m) { return m.value; }) }
      : null;

    var chartEvo = new Chart(ctxE, {
      type: 'line',
      data: {
        labels: (seriesJours || seriesMensuel || { labels: [] }).labels,
        datasets: [{
          label: 'Revenus (DH)',
          data: (seriesJours || seriesMensuel || { data: [] }).data,
          borderColor: '#4f46e5',
          backgroundColor: gradient(ctxE, '#4f46e5'),
          fill: true,
          tension: .38,
          borderWidth: 3,
          pointRadius: 3,
          pointBackgroundColor: '#fff',
          pointBorderWidth: 2,
          pointHoverRadius: 6
        }]
      },
      options: baseCartesian()
    });

    var range = document.getElementById('revenueRange');
    if (range) {
      range.querySelectorAll('.seg-btn').forEach(function (btn) {
        btn.addEventListener('click', function () {
          range.querySelectorAll('.seg-btn').forEach(function (b) { b.classList.remove('active'); });
          btn.classList.add('active');
          var s = btn.dataset.range === '7' ? seriesJours : seriesMensuel;
          if (!s) return;
          chartEvo.data.labels = s.labels;
          chartEvo.data.datasets[0].data = s.data;
          chartEvo.update();
        });
      });
    }
  }
})();
