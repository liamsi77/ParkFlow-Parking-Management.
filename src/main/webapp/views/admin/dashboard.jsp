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

  <div class="page-head">
    <div>
      <h2>Vue d'ensemble du système</h2>
      <p class="page-sub">Parc, comptes, réservations et revenus ParkFlow</p>
    </div>
    <div class="page-actions">
      <a class="btn btn-ghost" href="${ctx}/statistiques">Statistiques détaillées</a>
      <a class="btn btn-primary" href="${ctx}/parkings">Gérer les parkings</a>
    </div>
  </div>

  <div class="stats-grid stats-grid-4">
    <div class="stat-card">
      <span class="stat-ico ico-indigo"><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-building"/></svg></span>
      <div class="stat-body">
        <span class="stat-label">Parkings</span>
        <strong class="stat-value">${stats.parkingsOuverts} / ${stats.parkings}</strong>
        <span class="stat-sub">ouverts sur le parc</span>
      </div>
    </div>
    <div class="stat-card">
      <span class="stat-ico ico-emerald"><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-place"/></svg></span>
      <div class="stat-body">
        <span class="stat-label">Places libres</span>
        <strong class="stat-value">${stats.placesLibres}</strong>
        <span class="stat-sub">${stats.placesOccupees} occupées / ${stats.placesTotal}</span>
      </div>
    </div>
    <div class="stat-card">
      <span class="stat-ico ico-amber"><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-trend"/></svg></span>
      <div class="stat-body">
        <span class="stat-label">Revenu total</span>
        <strong class="stat-value">${app:money(stats.revenueTotal)}</strong>
        <span class="stat-sub">${app:money(stats.revenueMois)} ce mois-ci</span>
      </div>
    </div>
    <div class="stat-card">
      <span class="stat-ico ico-rose"><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-calendar"/></svg></span>
      <div class="stat-body">
        <span class="stat-label">Réservations actives</span>
        <strong class="stat-value">${stats.reservationsActives}</strong>
        <span class="stat-sub">${stats.reservationsTotal} au total</span>
      </div>
    </div>
  </div>

  <div class="mini-grid">
    <div class="mini-stat"><span>Clients</span><strong>${stats.clients}</strong><em>sur ${stats.utilisateurs} comptes</em></div>
    <div class="mini-stat"><span>Employés</span><strong>${stats.employes}</strong><em>personnel actif</em></div>
    <div class="mini-stat"><span>Abonnements actifs</span><strong>${stats.abonnementsActifs}</strong><em>${stats.abonnementsBientot} expirent sous 7 j</em></div>
    <div class="mini-stat"><span>Véhicules</span><strong>${stats.vehicules}</strong><em>enregistrés</em></div>
    <div class="mini-stat"><span>Soldes à recouvrer</span><strong>${stats.reservationsAvecSolde}</strong><em>réservation(s)</em></div>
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

  <div class="grid-2">
    <div class="card">
      <div class="card-head"><h3>Revenus mensuels</h3></div>
      <div class="card-body chart-box"><canvas id="chartMensuel"></canvas></div>
    </div>
    <div class="card">
      <div class="card-head"><h3>Parkings les plus rentables</h3></div>
      <div class="card-body chart-box"><canvas id="chartTop"></canvas></div>
    </div>
  </div>

  <div class="card">
    <div class="card-head">
      <h3>Réservations récentes</h3>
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
              <th>Arrivée</th>
              <th>Départ</th>
              <th class="num">Montant</th>
              <th>Statut</th>
              <th>Paiement</th>
            </tr>
          </thead>
          <tbody>
          <c:forEach items="${stats.reservationsRecentes}" var="r">
            <tr>
              <td><code><c:out value="${r.codeQr}"/></code></td>
              <td><c:out value="${empty r.parking ? '—' : r.parking}"/></td>
              <td><span class="place-chip"><c:out value="${empty r.place ? '—' : r.place}"/></span></td>
              <td>
                <c:choose>
                  <c:when test="${not empty r.debut}">
                    <fmt:parseDate value="${r.debut}" pattern="yyyy-MM-dd'T'HH:mm" var="dDebut"/>
                    <fmt:formatDate value="${dDebut}" pattern="dd/MM/yyyy HH:mm"/>
                  </c:when>
                  <c:otherwise>—</c:otherwise>
                </c:choose>
              </td>
              <td>
                <c:choose>
                  <c:when test="${not empty r.fin}">
                    <fmt:parseDate value="${r.fin}" pattern="yyyy-MM-dd'T'HH:mm" var="dFin"/>
                    <fmt:formatDate value="${dFin}" pattern="dd/MM/yyyy HH:mm"/>
                  </c:when>
                  <c:otherwise>—</c:otherwise>
                </c:choose>
              </td>
              <td class="num price">${app:money(r.montant)}</td>
              <td><span class="${app:badge(r.statut)}"><c:out value="${r.libelle}"/></span></td>
              <td><span class="${app:badge(r.statutPaiement)}"><c:out value="${r.statutPaiement}"/></span></td>
            </tr>
          </c:forEach>
          <c:if test="${empty stats.reservationsRecentes}">
            <tr><td colspan="8" class="empty-cell">Aucune réservation enregistrée.</td></tr>
          </c:if>
          </tbody>
        </table>
      </div>
    </div>
  </div>

  <div class="card">
    <div class="card-head"><h3>Administration</h3></div>
    <div class="card-body quick-actions">
      <a class="quick-action" href="${ctx}/utilisateurs">
        <span class="qa-ico ico-indigo"><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-users"/></svg></span>
        <strong>Gérer les comptes</strong><em>Utilisateurs et employés</em></a>
      <a class="quick-action" href="${ctx}/tarifs">
        <span class="qa-ico ico-emerald"><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-tag"/></svg></span>
        <strong>Tarification</strong><em>Tarifs horaires et journaliers</em></a>
      <a class="quick-action" href="${ctx}/paiements">
        <span class="qa-ico ico-amber"><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-card"/></svg></span>
        <strong>Paiements</strong><em>Encaissements et remboursements</em></a>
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
