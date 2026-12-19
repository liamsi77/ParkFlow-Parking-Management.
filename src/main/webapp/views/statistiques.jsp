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
        <span class="stat-sub">${app:money(stats.revenueTotal)} cumulé</span>
      </div>
    </div>
    <div class="stat-card">
      <span class="stat-ico ico-amber"><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-place"/></svg></span>
      <div class="stat-body">
        <span class="stat-label">Occupation</span>
        <strong class="stat-value">${app:pct(stats.tauxOccupation)}</strong>
        <span class="stat-sub">${stats.placesOccupees} / ${stats.placesTotal} places</span>
      </div>
    </div>
    <div class="stat-card">
      <span class="stat-ico ico-rose"><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-calendar"/></svg></span>
      <div class="stat-body">
        <span class="stat-label">Réservations</span>
        <strong class="stat-value">${stats.reservationsTotal}</strong>
        <span class="stat-sub">${stats.reservationsActives} actives</span>
      </div>
    </div>
  </div>

  <div class="card">
    <div class="card-head">
      <h3>Évolution des revenus</h3>
      <div class="seg" id="revenueRange">
        <button class="seg-btn active" data-range="7" type="button">7 jours</button>
        <button class="seg-btn" data-range="12m" type="button">12 mois</button>
      </div>
    </div>
    <div class="card-body chart-box chart-box-lg"><canvas id="chartEvo"></canvas></div>
  </div>

  <div class="grid-2">
    <div class="card">
      <div class="card-head"><h3>Top 5 des parkings (revenus)</h3></div>
      <div class="card-body chart-box"><canvas id="chartTop"></canvas></div>
    </div>
    <div class="card">
      <div class="card-head"><h3>Modes de paiement</h3></div>
      <div class="card-body chart-box"><canvas id="chartModes"></canvas></div>
    </div>
  </div>

  <div class="grid-2">
    <div class="card">
      <div class="card-head"><h3>Occupation par parking</h3></div>
      <div class="card-body chart-box"><canvas id="chartOccupation"></canvas></div>
    </div>
    <div class="card">
      <div class="card-head"><h3>Réservations par statut</h3></div>
      <div class="card-body chart-box"><canvas id="chartStatuts"></canvas></div>
    </div>
  </div>

  <div class="card">
    <div class="card-head"><h3>Détail des modes de paiement</h3></div>
    <div class="table-wrap">
      <table class="table" id="tableModes">
        <thead>
          <tr>
            <th class="sortable" data-type="text">Mode</th>
            <th class="sortable" data-type="num">Transactions</th>
            <th class="sortable" data-type="num">Montant total</th>
            <th>Part</th>
          </tr>
        </thead>
        <tbody>
        <c:set var="totalModes" value="0"/>
        <c:forEach var="m" items="${stats.modesPaiement}">
          <c:set var="totalModes" value="${totalModes + m.count}"/>
        </c:forEach>
        <c:forEach var="m" items="${stats.modesPaiement}">
          <tr>
            <td><strong>${m.libelle}</strong></td>
            <td class="num">${m.count}</td>
            <td class="num">${app:money(m.montant)}</td>
            <td>
              <div class="progress"><div class="progress-bar bar-info"
                   style="width:${totalModes == 0 ? 0 : (m.count * 100.0) / totalModes}%"></div></div>
              <span class="progress-label">${app:pct(totalModes == 0 ? 0 : (m.count * 100.0) / totalModes)}</span>
            </td>
          </tr>
        </c:forEach>
        <c:if test="${empty stats.modesPaiement}">
          <tr><td colspan="4" class="empty-cell">Aucun paiement enregistré.</td></tr>
        </c:if>
        </tbody>
      </table>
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
