<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<%@ taglib uri="/tags/app" prefix="app" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" scope="request"/>
<jsp:include page="/fragments/head.jspf"/>
<jsp:include page="/fragments/sidebar.jspf"/>

<div class="content">
<jsp:include page="/fragments/topbar.jspf"/>
<main class="main">

  <div class="page-head">
    <div>
      <h2>Entrée / Sortie</h2>
      <p class="page-sub">Guichet : suivi des véhicules présents et calcul automatique du montant</p>
    </div>
  </div>

  <div class="card card-accent">
    <div class="card-body">
      <form class="gate-search" method="get" action="${ctx}/entree-sortie">
        <div class="search-field search-field-lg">
          <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-scan"/></svg>
          <input type="search" name="q" value="<c:out value='${q}'/>" autofocus
                 placeholder="Scanner un QR code, saisir une immatriculation ou un n° de réservation…">
        </div>
        <button class="btn btn-primary btn-lg" type="submit">Rechercher</button>
      </form>
    </div>
  </div>

  <c:if test="${not empty resultats}">
    <div class="card">
      <div class="card-head"><h3>Résultats de la recherche</h3></div>
      <div class="table-wrap">
        <table class="table">
          <thead>
            <tr>
              <th>Réservation</th><th>Véhicule</th><th>Place</th><th>Créneau</th>
              <th>Statut</th><th class="actions-th">Action</th>
            </tr>
          </thead>
          <tbody>
          <c:forEach var="r" items="${resultats}">
            <tr>
              <td><strong>#${r.id}</strong><br><em class="mono muted">${r.codeQr}</em></td>
              <td><span class="plate">${r.vehicule.immatriculation}</span><br><em class="muted">${r.vehicule.libelle}</em></td>
              <td>${r.place.numeroPlace}<br><em class="muted">${r.place.parking.nom}</em></td>
              <td>${app:dt(r.dateDebutPrevue)}<br><em class="muted">→ ${app:dt(r.dateFinPrevue)}</em></td>
              <td><span class="${app:badge(r.statut.name())}">${r.statut.name() eq 'EN_ATTENTE' ? 'En attente' : r.statut.name() eq 'CONFIRMEE' ? 'Confirmée' : r.statut.name() eq 'EN_COURS' ? 'En cours' : r.statut.name() eq 'TERMINEE' ? 'Terminée' : 'Annulée'}</span></td>
              <td class="actions">
                <c:choose>
                  <c:when test="${r.entreeReelle == null and r.statut.name() ne 'ANNULEE' and r.statut.name() ne 'TERMINEE'}">
                    <c:if test="${sessionScope.user.role ne 'CLIENT'}">
                      <form class="inline-form" method="post" action="${ctx}/entree-sortie">
                        <input type="hidden" name="action" value="entree">
                        <input type="hidden" name="id" value="${r.id}">
                        <button class="btn btn-sm btn-success" type="submit">
                          <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-enter"/></svg> Entrée
                        </button>
                      </form>
                    </c:if>
                  </c:when>
                  <c:when test="${r.entreeReelle != null and r.sortieReelle == null}">
                    <c:if test="${sessionScope.user.role ne 'CLIENT'}">
                      <form class="inline-form" method="post" action="${ctx}/entree-sortie">
                        <input type="hidden" name="action" value="sortie">
                        <input type="hidden" name="id" value="${r.id}">
                        <button class="btn btn-sm btn-primary" type="submit">
                          <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-exit"/></svg> Sortie
                        </button>
                      </form>
                    </c:if>
                  </c:when>
                  <c:otherwise>
                    <span class="muted">Terminé</span>
                  </c:otherwise>
                </c:choose>
              </td>
            </tr>
          </c:forEach>
          </tbody>
        </table>
      </div>
    </div>
  </c:if>

  <div class="grid-2">
    <div class="card">
      <div class="card-head">
        <h3><span class="dot dot-warning"></span> En attente d'entrée</h3>
        <span class="count-pill">${fn:length(enAttente)}</span>
      </div>
      <div class="table-wrap">
        <table class="table table-compact">
          <thead><tr><th>Rés.</th><th>Véhicule</th><th>Place</th><th>Prévu jusqu'à</th><th></th></tr></thead>
          <tbody>
          <c:forEach var="r" items="${enAttente}">
            <tr>
              <td><strong>#${r.id}</strong></td>
              <td><span class="plate plate-sm">${r.vehicule.immatriculation}</span></td>
              <td>${r.place.numeroPlace}</td>
              <td class="muted">${app:dt(r.dateFinPrevue)}</td>
              <td class="actions">
                <c:if test="${sessionScope.user.role ne 'CLIENT'}">
                  <form class="inline-form" method="post" action="${ctx}/entree-sortie">
                    <input type="hidden" name="action" value="entree">
                    <input type="hidden" name="id" value="${r.id}">
                    <button class="icon-btn icon-btn-sm icon-btn-success" title="Marquer l'entrée" type="submit">
                      <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-enter"/></svg>
                    </button>
                  </form>
                </c:if>
              </td>
            </tr>
          </c:forEach>
          <c:if test="${empty enAttente}">
            <tr><td colspan="5" class="empty-cell">Aucun véhicule en attente d'entrée.</td></tr>
          </c:if>
          </tbody>
        </table>
      </div>
    </div>

    <div class="card">
      <div class="card-head">
        <h3><span class="dot dot-info"></span> Présents dans le parking</h3>
        <span class="count-pill">${fn:length(enCours)}</span>
      </div>
      <div class="table-wrap">
        <table class="table table-compact">
          <thead><tr><th>Rés.</th><th>Véhicule</th><th>Place</th><th>Entrée</th><th>Durée</th><th></th></tr></thead>
          <tbody>
          <c:forEach var="r" items="${enCours}">
            <tr>
              <td><strong>#${r.id}</strong></td>
              <td><span class="plate plate-sm">${r.vehicule.immatriculation}</span></td>
              <td>${r.place.numeroPlace}</td>
              <td class="muted">${app:dt(r.entreeReelle)}</td>
              <td><span class="badge badge-info">${app:dur(r.dureeReelleMinutes())}</span></td>
              <td class="actions">
                <c:if test="${sessionScope.user.role ne 'CLIENT'}">
                  <form class="inline-form" method="post" action="${ctx}/entree-sortie"
                        data-confirm="Enregistrer la sortie du véhicule ${r.vehicule.immatriculation} ? Le montant sera calculé.">
                    <input type="hidden" name="action" value="sortie">
                    <input type="hidden" name="id" value="${r.id}">
                    <button class="icon-btn icon-btn-sm icon-btn-primary" title="Marquer la sortie" type="submit">
                      <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-exit"/></svg>
                    </button>
                  </form>
                </c:if>
              </td>
            </tr>
          </c:forEach>
          <c:if test="${empty enCours}">
            <tr><td colspan="6" class="empty-cell">Aucun véhicule présent.</td></tr>
          </c:if>
          </tbody>
        </table>
      </div>
    </div>
  </div>

</main>
</div><!-- /.content -->
</div><!-- /.layout -->

<script src="${ctx}/assets/js/app.js"></script>
</body>
</html>
