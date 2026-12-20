<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="/tags/app" prefix="app" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" scope="request"/>
<jsp:include page="/fragments/head.jspf"/>
<jsp:include page="/fragments/sidebar.jspf"/>

<div class="content">
<jsp:include page="/fragments/topbar.jspf"/>
<main class="main">

  <jsp:useBean id="now" class="java.util.Date"/>
  <div class="page-head">
    <div>
      <h2>Exploitation du jour</h2>
      <p class="page-sub">Arrivées, départs et encaissements — <fmt:formatDate value="${now}" pattern="EEEE dd MMMM yyyy"/></p>
    </div>
    <div class="page-actions">
      <a class="btn btn-ghost" href="${ctx}/reservations">Réservations</a>
      <a class="btn btn-primary" href="${ctx}/entree-sortie">Entrée / Sortie</a>
    </div>
  </div>

  <div class="stats-grid stats-grid-4">
    <div class="stat-card">
      <span class="stat-ico ico-indigo"><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-enter"/></svg></span>
      <div class="stat-body">
        <span class="stat-label">Arrivées prévues</span>
        <strong class="stat-value">${stats.entreesPrevues}</strong>
        <span class="stat-sub">${stats.entreesJour} déjà entrée(s) aujourd'hui</span>
      </div>
    </div>
    <div class="stat-card">
      <span class="stat-ico ico-rose"><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-exit"/></svg></span>
      <div class="stat-body">
        <span class="stat-label">Départs prévus</span>
        <strong class="stat-value">${stats.sortiesPrevues}</strong>
        <span class="stat-sub">${stats.sortiesJour} déjà sorti(s) aujourd'hui</span>
      </div>
    </div>
    <div class="stat-card">
      <span class="stat-ico ico-emerald"><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-car"/></svg></span>
      <div class="stat-body">
        <span class="stat-label">Véhicules présents</span>
        <strong class="stat-value">${stats.vehiculesPresents}</strong>
        <span class="stat-sub">${stats.placesOccupees} / ${stats.placesTotal} places occupées</span>
      </div>
    </div>
    <div class="stat-card">
      <span class="stat-ico ico-amber"><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-alert"/></svg></span>
      <div class="stat-body">
        <span class="stat-label">À vérifier</span>
        <strong class="stat-value">${stats.enAttenteVerification}</strong>
        <span class="stat-sub">réservation(s) en attente</span>
      </div>
    </div>
  </div>

  <div class="mini-grid">
    <div class="mini-stat"><span>Encaissement du jour</span><strong>${app:money(stats.revenueJour)}</strong><em>encaissé</em></div>
    <div class="mini-stat"><span>Encaissement du mois</span><strong>${app:money(stats.revenueMois)}</strong><em>ce mois-ci</em></div>
    <div class="mini-stat"><span>Soldes à recouvrer</span><strong>${stats.reservationsAvecSolde}</strong><em>réservation(s)</em></div>
    <div class="mini-stat"><span>Occupation</span><strong>${app:pct(stats.tauxOccupation)}</strong><em>taux actuel</em></div>
    <div class="mini-stat"><span>Réservations actives</span><strong>${stats.reservationsActives}</strong><em>en cours</em></div>
  </div>

  <div class="grid-2">
    <div class="card">
      <div class="card-head"><h3>Revenus des 7 derniers jours</h3></div>
      <div class="card-body chart-box"><canvas id="chartJours"></canvas></div>
    </div>
    <div class="card">
      <div class="card-head"><h3>Occupation par parking</h3></div>
      <div class="card-body chart-box"><canvas id="chartOccupation"></canvas></div>
    </div>
  </div>

  <div class="card">
    <div class="card-head">
      <h3>À traiter maintenant</h3>
    </div>
    <div class="card-body quick-actions">
      <a class="quick-action" href="${ctx}/entree-sortie">
        <span class="qa-ico ico-indigo"><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-scan"/></svg></span>
        <strong>Enregistrer une entrée</strong><em>Scanner ou saisir le code QR</em></a>
      <a class="quick-action" href="${ctx}/entree-sortie">
        <span class="qa-ico ico-rose"><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-exit"/></svg></span>
        <strong>Enregistrer une sortie</strong><em>Calcul du montant et du solde</em></a>
      <a class="quick-action" href="${ctx}/paiements">
        <span class="qa-ico ico-amber"><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-card"/></svg></span>
        <strong>Encaisser un solde</strong><em>${stats.reservationsAvecSolde} en attente</em></a>
    </div>
  </div>

  <div class="card">
    <div class="card-head">
      <h3>Réservations en attente de vérification</h3>
      <a class="btn btn-ghost btn-sm" href="${ctx}/reservations">Toutes les réservations</a>
    </div>
    <div class="card-body" style="padding-top:8px">
      <div class="table-wrap">
        <table class="table">
          <thead>
            <tr>
              <th>Code QR</th>
              <th>Parking</th>
              <th>Place</th>
              <th>Arrivée prévue</th>
              <th>Départ prévu</th>
              <th class="num">Montant</th>
              <th>Statut</th>
            </tr>
          </thead>
          <tbody>
          <c:forEach items="${stats.reservationsEnAttente}" var="r">
            <tr>
              <td><code><c:out value="${r.codeQr}"/></code></td>
              <td><c:out value="${empty r.parking ? '—' : r.parking}"/></td>
              <td><span class="place-chip"><c:out value="${empty r.place ? '—' : r.place}"/></span></td>
              <td>
                <c:choose>
                  <c:when test="${not empty r.debut}">
                    <fmt:parseDate value="${r.debut}" pattern="yyyy-MM-dd'T'HH:mm" var="dDebut"/>
                    <fmt:formatDate value="${dDebut}" pattern="dd/MM HH:mm"/>
                  </c:when>
                  <c:otherwise>—</c:otherwise>
                </c:choose>
              </td>
              <td>
                <c:choose>
                  <c:when test="${not empty r.fin}">
                    <fmt:parseDate value="${r.fin}" pattern="yyyy-MM-dd'T'HH:mm" var="dFin"/>
                    <fmt:formatDate value="${dFin}" pattern="dd/MM HH:mm"/>
                  </c:when>
                  <c:otherwise>—</c:otherwise>
                </c:choose>
              </td>
              <td class="num price">${app:money(r.montant)}</td>
              <td><span class="${app:badge(r.statut)}"><c:out value="${r.libelle}"/></span></td>
            </tr>
          </c:forEach>
          <c:if test="${empty stats.reservationsEnAttente}">
            <tr><td colspan="7" class="empty-cell">Aucune réservation en attente de vérification.</td></tr>
          </c:if>
          </tbody>
        </table>
      </div>
    </div>
  </div>

</main>
</div><!-- /.content -->
</div><!-- /.layout -->

<script>window.DASH = ${statsJson};</script>
<script src="${ctx}/assets/vendor/chart.umd.js"></script>
<script src="${ctx}/assets/js/charts.js"></script>
<script src="${ctx}/assets/js/app.js"></script>
</body>
</html>
