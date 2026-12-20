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
      <h2>Bonjour <c:out value="${sessionScope.user.prenom}"/></h2>
      <p class="page-sub">Votre espace de réservation ParkFlow</p>
    </div>
    <div class="page-actions">
      <a class="btn btn-ghost" href="${ctx}/decouvrir">Voir les parkings</a>
      <a class="btn btn-primary" href="${ctx}/reservations?action=new">Réserver une place</a>
    </div>
  </div>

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
      <span class="stat-ico ico-emerald"><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-check"/></svg></span>
      <div class="stat-body">
        <span class="stat-label">À venir</span>
        <strong class="stat-value">${stats.reservationsAVenir}</strong>
        <span class="stat-sub">${stats.reservationsTerminees} terminées</span>
      </div>
    </div>
    <div class="stat-card">
      <span class="stat-ico ico-amber"><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-trend"/></svg></span>
      <div class="stat-body">
        <span class="stat-label">Total dépensé</span>
        <strong class="stat-value">${app:money(stats.totalDepense)}</strong>
        <span class="stat-sub">toutes périodes</span>
      </div>
    </div>
    <div class="stat-card">
      <span class="stat-ico ico-rose"><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-ticket"/></svg></span>
      <div class="stat-body">
        <span class="stat-label">Abonnement</span>
        <strong class="stat-value" style="font-size:17px">
          <c:choose>
            <c:when test="${stats.monAbonnement}"><c:out value="${stats.aboType}"/></c:when>
            <c:otherwise>Aucun</c:otherwise>
          </c:choose>
        </strong>
        <span class="stat-sub">
          <c:choose>
            <c:when test="${stats.monAbonnement}">
              <c:out value="${stats.aboParking}"/> · <c:out value="${stats.aboJoursRestants}"/> j restants
            </c:when>
            <c:otherwise>${stats.mesVehicules} véhicule(s) enregistré(s)</c:otherwise>
          </c:choose>
        </span>
      </div>
    </div>
  </div>

  <div class="grid-2">
    <div class="card">
      <div class="card-head"><h3>Mes réservations par statut</h3></div>
      <div class="card-body chart-box"><canvas id="chartStatuts"></canvas></div>
    </div>
    <div class="card">
      <div class="card-head"><h3>Mes dépenses mensuelles</h3></div>
      <div class="card-body chart-box"><canvas id="chartMensuel"></canvas></div>
    </div>
  </div>

  <div class="card">
    <div class="card-head">
      <h3>Mes dernières réservations</h3>
      <a class="btn btn-ghost btn-sm" href="${ctx}/reservations">Tout voir</a>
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
            <tr><td colspan="8" class="empty-cell">Aucune réservation pour l'instant.</td></tr>
          </c:if>
          </tbody>
        </table>
      </div>
    </div>
  </div>

  <div class="card">
    <div class="card-head"><h3>Actions rapides</h3></div>
    <div class="card-body quick-actions">
      <a class="quick-action" href="${ctx}/decouvrir">
        <span class="qa-ico ico-indigo"><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-building"/></svg></span>
        <strong>Trouver un parking</strong><em>Disponibilités en temps réel</em></a>
      <a class="quick-action" href="${ctx}/reservations?action=new">
        <span class="qa-ico ico-emerald"><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-calendar"/></svg></span>
        <strong>Réserver une place</strong><em>Choisir parking, créneau et véhicule</em></a>
      <a class="quick-action" href="${ctx}/paiements">
        <span class="qa-ico ico-amber"><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-card"/></svg></span>
        <strong>Mes paiements</strong><em>Consulter l'historique</em></a>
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
