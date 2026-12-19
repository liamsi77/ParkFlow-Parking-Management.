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

<c:choose>
<%-- ===================== CLIENT ===================== --%>
<c:when test="${isClient}">

  <div class="stats-grid stats-grid-4">
    <div class="stat-card">
      <span class="stat-ico ico-indigo"><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-calendar"/></svg></span>
      <div class="stat-body">
        <span class="stat-label">Mes réservations</span>
        <strong class="stat-value">${stats.mesReservations}</strong>
        <span class="stat-sub">${stats.reservationsActives} en cours</span>
      </div>
    </div>
    <div class="stat-card">
      <span class="stat-ico ico-emerald"><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-car"/></svg></span>
      <div class="stat-body">
        <span class="stat-label">Mes véhicules</span>
        <strong class="stat-value">${stats.mesVehicules}</strong>
        <span class="stat-sub">immatriculés</span>
      </div>
    </div>
    <div class="stat-card">
      <span class="stat-ico ico-amber"><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-card"/></svg></span>
      <div class="stat-body">
        <span class="stat-label">Total dépensé</span>
        <strong class="stat-value">${app:money(stats.totalDepense)}</strong>
        <span class="stat-sub">sur l'ensemble de vos paiements</span>
      </div>
    </div>
    <div class="stat-card ${stats.monAbonnement ? 'stat-card-highlight' : ''}">
      <span class="stat-ico ico-rose"><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-ticket"/></svg></span>
      <div class="stat-body">
        <span class="stat-label">Mon abonnement</span>
        <strong class="stat-value">${stats.monAbonnement ? stats.aboJoursRestants : 0} j</strong>
        <span class="stat-sub">${stats.monAbonnement ? stats.aboType : 'Aucun abonnement actif'}</span>
      </div>
    </div>
  </div>

  <c:if test="${stats.monAbonnement}">
    <div class="card card-accent">
      <div class="card-body abo-banner">
        <div>
          <h3><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-ticket"/></svg> Abonnement actif</h3>
          <p>Type <strong>${stats.aboType}</strong> au parking <strong>${stats.aboParking}</strong> —
            expire le <strong>${stats.aboFin}</strong>.</p>
        </div>
        <a class="btn btn-primary" href="${ctx}/abonnements">Gérer mes abonnements</a>
      </div>
    </div>
  </c:if>

  <div class="grid-2">
    <div class="card">
      <div class="card-head"><h3>Mes réservations par statut</h3></div>
      <div class="card-body chart-box"><canvas id="chartStatuts"></canvas></div>
    </div>
    <div class="card">
      <div class="card-head"><h3>Mes dépenses mensuelles</h3></div>
      <div class="card-body chart-box"><canvas id="chartRevenue"></canvas></div>
    </div>
  </div>

  <div class="card">
    <div class="card-head">
      <h3>Actions rapides</h3>
    </div>
    <div class="card-body quick-actions">
      <a class="quick-action" href="${ctx}/reservations?action=new"><span class="qa-ico ico-indigo"><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-calendar"/></svg></span><strong>Réserver une place</strong><em>Choisir parking, créneau et véhicule</em></a>
      <a class="quick-action" href="${ctx}/vehicules?action=new"><span class="qa-ico ico-emerald"><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-car"/></svg></span><strong>Ajouter un véhicule</strong><em>Plaque, marque et type</em></a>
      <a class="quick-action" href="${ctx}/paiements"><span class="qa-ico ico-amber"><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-card"/></svg></span><strong>Mes paiements</strong><em>Consulter l'historique</em></a>
    </div>
  </div>

</c:when>

<%-- ===================== ADMIN / EMPLOYE ===================== --%>
<c:otherwise>

  <div class="stats-grid stats-grid-4">
    <div class="stat-card">
      <span class="stat-ico ico-emerald"><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-trend"/></svg></span>
      <div class="stat-body">
        <span class="stat-label">Revenu du jour</span>
        <strong class="stat-value">${app:money(stats.revenueJour)}</strong>
        <span class="stat-sub">${stats.entreesJour} entrées · ${stats.sortiesJour} sorties</span>
      </div>
    </div>
    <div class="stat-card">
      <span class="stat-ico ico-indigo"><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-trend"/></svg></span>
      <div class="stat-body">
        <span class="stat-label">Revenu du mois</span>
        <strong class="stat-value">${app:money(stats.revenueMois)}</strong>
        <span class="stat-sub">${app:money(stats.revenueTotal)} au total</span>
      </div>
    </div>
    <div class="stat-card">
      <span class="stat-ico ico-amber"><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-place"/></svg></span>
      <div class="stat-body">
        <span class="stat-label">Taux d'occupation</span>
        <strong class="stat-value">${app:pct(stats.tauxOccupation)}</strong>
        <span class="stat-sub">${stats.placesOccupees} / ${stats.placesTotal} places</span>
      </div>
    </div>
    <div class="stat-card">
      <span class="stat-ico ico-rose"><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-calendar"/></svg></span>
      <div class="stat-body">
        <span class="stat-label">Réservations actives</span>
        <strong class="stat-value">${stats.reservationsActives}</strong>
        <span class="stat-sub">${stats.reservationsTotal} au total · ${stats.abonnementsActifs} abonnements</span>
      </div>
    </div>
  </div>

  <div class="mini-grid">
    <div class="mini-stat"><span>Parkings</span><strong>${stats.parkingsOuverts} / ${stats.parkings}</strong><em>ouverts</em></div>
    <div class="mini-stat"><span>Clients</span><strong>${stats.clients}</strong><em>sur ${stats.utilisateurs} comptes</em></div>
    <div class="mini-stat"><span>Véhicules</span><strong>${stats.vehicules}</strong><em>enregistrés</em></div>
    <div class="mini-stat"><span>Paiements</span><strong>${stats.paiementsTotal}</strong><em>transactions</em></div>
    <div class="mini-stat"><span>Abonnements expirent</span><strong>${stats.abonnementsBientot}</strong><em>sous 7 jours</em></div>
  </div>

  <div class="grid-2">
    <div class="card">
      <div class="card-head"><h3>Revenus — 7 derniers jours</h3><span class="card-tag">DH</span></div>
      <div class="card-body chart-box"><canvas id="chartJours"></canvas></div>
    </div>
    <div class="card">
      <div class="card-head"><h3>Réservations par statut</h3></div>
      <div class="card-body chart-box"><canvas id="chartStatuts"></canvas></div>
    </div>
  </div>

  <div class="grid-2">
    <div class="card">
      <div class="card-head"><h3>Occupation par parking</h3></div>
      <div class="card-body chart-box"><canvas id="chartOccupation"></canvas></div>
    </div>
    <div class="card">
      <div class="card-head"><h3>Revenus mensuels</h3><span class="card-tag">12 mois</span></div>
      <div class="card-body chart-box"><canvas id="chartMensuel"></canvas></div>
    </div>
  </div>

  <div class="card">
    <div class="card-head">
      <h3>Occupation détaillée</h3>
      <a class="link" href="${ctx}/places">Voir toutes les places →</a>
    </div>
    <div class="table-wrap">
      <table class="table" id="tableOccupation">
        <thead>
          <tr>
            <th class="sortable" data-type="text">Parking</th>
            <th class="sortable" data-type="num">Occupées</th>
            <th class="sortable" data-type="num">Réservées</th>
            <th class="sortable" data-type="num">Libres</th>
            <th class="sortable" data-type="num">Hors service</th>
            <th class="sortable" data-type="num">Total</th>
            <th>Occupation</th>
          </tr>
        </thead>
        <tbody>
        <c:forEach var="o" items="${stats.occupation}">
          <tr>
            <td><strong>${o.nom}</strong></td>
            <td class="num">${o.occupee}</td>
            <td class="num">${o.reservee}</td>
            <td class="num">${o.libre}</td>
            <td class="num">${o.horsService}</td>
            <td class="num">${o.total}</td>
            <td>
              <c:set var="taux" value="${o.total == 0 ? 0 : (o.occupee * 100.0) / o.total}"/>
              <div class="progress"><div class="progress-bar ${taux > 80 ? 'bar-danger' : taux > 50 ? 'bar-warning' : 'bar-success'}"
                   style="width:${taux}%"></div></div>
              <span class="progress-label">${app:pct(taux)}</span>
            </td>
          </tr>
        </c:forEach>
        <c:if test="${empty stats.occupation}">
          <tr><td colspan="7" class="empty-cell">Aucune donnée d'occupation.</td></tr>
        </c:if>
        </tbody>
      </table>
    </div>
  </div>

</c:otherwise>
</c:choose>

</main>
</div><!-- /.content -->
</div><!-- /.layout -->

<script>window.DASH = ${statsJson};</script>
<script src="${ctx}/assets/vendor/chart.umd.js"></script>
<script src="${ctx}/assets/js/charts.js"></script>
<script src="${ctx}/assets/js/app.js"></script>
</body>
</html>
