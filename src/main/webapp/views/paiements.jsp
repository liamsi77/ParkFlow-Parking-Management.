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
      <h2>Paiements</h2>
      <p class="page-sub">Encaissement, remboursements et suivi des règlements</p>
    </div>
    <c:if test="${sessionScope.user.role ne 'CLIENT'}">
      <div class="page-actions">
        <button class="btn btn-primary" type="button" data-open="modal-paiement" data-mode="new">
          <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-plus"/></svg> Nouveau paiement
        </button>
      </div>
    </c:if>
  </div>

  <div class="card">
    <div class="toolbar">
      <form class="filters" method="get" action="${ctx}/paiements">
        <div class="search-field">
          <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-search"/></svg>
          <input type="search" name="q" value="<c:out value='${q}'/>" placeholder="Référence, réservation, client…">
        </div>
        <select name="statut" class="select">
          <option value="">Tous les statuts</option>
          <option value="EN_ATTENTE" ${filtreStatut eq 'EN_ATTENTE' ? 'selected' : ''}>En attente</option>
          <option value="VALIDE" ${filtreStatut eq 'VALIDE' ? 'selected' : ''}>Validé</option>
          <option value="REFUSE" ${filtreStatut eq 'REFUSE' ? 'selected' : ''}>Refusé</option>
          <option value="REMBOURSE" ${filtreStatut eq 'REMBOURSE' ? 'selected' : ''}>Remboursé</option>
        </select>
        <select name="mode" class="select">
          <option value="">Tous les modes</option>
          <option value="ESPECES" ${filtreMode eq 'ESPECES' ? 'selected' : ''}>Espèces</option>
          <option value="CARTE_BANCAIRE" ${filtreMode eq 'CARTE_BANCAIRE' ? 'selected' : ''}>Carte bancaire</option>
          <option value="EN_LIGNE" ${filtreMode eq 'EN_LIGNE' ? 'selected' : ''}>En ligne</option>
        </select>
        <button class="btn btn-ghost" type="submit">Filtrer</button>
        <c:if test="${not empty q or not empty filtreStatut or not empty filtreMode}">
          <a class="btn btn-ghost" href="${ctx}/paiements">Réinitialiser</a>
        </c:if>
      </form>
      <span class="count-pill">${fn:length(paiements)} résultat(s)</span>
    </div>

    <div class="table-wrap">
      <table class="table" id="mainTable">
        <thead>
          <tr>
            <th class="sortable" data-type="text">Référence</th>
            <th class="sortable" data-type="text">Réservation</th>
            <th class="sortable" data-type="num">Montant</th>
            <th class="sortable" data-type="text">Mode</th>
            <th class="sortable" data-type="text">Date</th>
            <th class="sortable" data-type="text">Statut</th>
            <th class="actions-th">Actions</th>
          </tr>
        </thead>
        <tbody>
        <c:forEach var="pm" items="${paiements}">
          <tr>
            <td class="mono">${pm.referenceTransaction}</td>
            <td>
              <div class="cell-stack">
                <strong>#${pm.reservation.id}</strong>
                <em class="muted">${pm.reservation.client.prenom} ${pm.reservation.client.nom}</em>
              </div>
            </td>
            <td class="num price">${app:money(pm.montant)}</td>
            <td>${pm.modeLibelle}</td>
            <td class="muted">${app:dt(pm.datePaiement)}</td>
            <td><span class="${app:badge(pm.statut.name())}">${pm.statut.name() eq 'VALIDE' ? 'Validé' : pm.statut.name() eq 'REFUSE' ? 'Refusé' : pm.statut.name() eq 'REMBOURSE' ? 'Remboursé' : 'En attente'}</span></td>
            <td class="actions">
              <c:if test="${pm.statut.name() eq 'VALIDE' and sessionScope.user.role ne 'CLIENT'}">
                <form class="inline-form" method="post" action="${ctx}/paiements"
                      data-confirm="Rembourser ${app:money(pm.montant)} (réf. ${pm.referenceTransaction}) ?">
                  <input type="hidden" name="action" value="rembourser">
                  <input type="hidden" name="id" value="${pm.id}">
                  <button class="icon-btn icon-btn-sm icon-btn-warning" title="Rembourser" type="submit">
                    <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-refresh"/></svg>
                  </button>
                </form>
              </c:if>
              <c:if test="${pm.statut.name() ne 'REMBOURSE' and pm.statut.name() ne 'REFUSE' and sessionScope.user.role ne 'CLIENT'}">
                <form class="inline-form" method="post" action="${ctx}/paiements"
                      data-confirm="Refuser ce paiement ?">
                  <input type="hidden" name="action" value="refuser">
                  <input type="hidden" name="id" value="${pm.id}">
                  <button class="icon-btn icon-btn-sm icon-btn-danger" title="Refuser" type="submit">
                    <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-x"/></svg>
                  </button>
                </form>
              </c:if>
              <c:if test="${sessionScope.user.role eq 'CLIENT'}"><span class="muted">—</span></c:if>
            </td>
          </tr>
        </c:forEach>
        <c:if test="${empty paiements}">
          <tr><td colspan="7" class="empty-cell">
            <div class="empty">
              <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-card"/></svg>
              <p>Aucun paiement enregistré.</p>
            </div>
          </td></tr>
        </c:if>
        </tbody>
      </table>
    </div>
  </div>

</main>
</div><!-- /.content -->
</div><!-- /.layout -->

<!-- ============ MODAL PAIEMENT ============ -->
<div class="modal-overlay" id="modal-paiement" hidden>
  <div class="modal" role="dialog" aria-modal="true" aria-labelledby="modal-paiement-title">
    <div class="modal-head">
      <h3 id="modal-paiement-title">Nouveau paiement</h3>
      <button class="icon-btn" type="button" data-close><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-x"/></svg></button>
    </div>
    <form method="post" action="${ctx}/paiements" novalidate>
      <input type="hidden" name="action" value="create" data-action-field>
      <div class="modal-body">
        <c:if test="${empty apayer}">
          <div class="info-strip info-strip-warning">
            <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-info"/></svg>
            <span><c:out value="${apayerRaison}"/>
              <c:if test="${apayerSortie}">
                <a href="${ctx}/entree-sortie">Enregistrer une sortie dans le module Entrée / Sortie →</a>
              </c:if>
            </span>
          </div>
        </c:if>
        <div class="form-grid">
          <div class="field field-full ${not empty errors.id_reservation ? 'has-error' : ''}">
            <label for="pm-resa">Réservation à payer *</label>
            <select id="pm-resa" name="id_reservation" required>
              <option value="">— Choisir —</option>
              <c:forEach var="a" items="${apayer}">
                <option value="${a.id}">${a.label}</option>
              </c:forEach>
            </select>
            <c:if test="${not empty errors.id_reservation}"><span class="field-error">${errors.id_reservation}</span></c:if>
          </div>
          <div class="field ${not empty errors.montant ? 'has-error' : ''}">
            <label for="pm-montant">Montant (DH) *</label>
            <input id="pm-montant" type="number" step="0.01" min="0.01" name="montant" required placeholder="50.00"
                   value="<c:out value='${param.montant}'/>">
            <c:if test="${not empty errors.montant}"><span class="field-error">${errors.montant}</span></c:if>
          </div>
          <div class="field ${not empty errors.mode_paiement ? 'has-error' : ''}">
            <label for="pm-mode">Mode *</label>
            <select id="pm-mode" name="mode_paiement" required>
              <option value="">— Choisir —</option>
              <option value="ESPECES" ${param.mode_paiement eq 'ESPECES' ? 'selected' : ''}>Espèces</option>
              <option value="CARTE_BANCAIRE" ${param.mode_paiement eq 'CARTE_BANCAIRE' ? 'selected' : ''}>Carte bancaire</option>
              <option value="EN_LIGNE" ${param.mode_paiement eq 'EN_LIGNE' ? 'selected' : ''}>En ligne</option>
            </select>
            <c:if test="${not empty errors.mode_paiement}"><span class="field-error">${errors.mode_paiement}</span></c:if>
          </div>
        </div>
        <div class="info-strip">
          <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-info"/></svg>
          <span>Le montant ne peut pas dépasser le solde restant de la réservation.
            Le statut de paiement de la réservation est recalculé automatiquement.</span>
        </div>
      </div>
      <div class="modal-foot">
        <button class="btn btn-ghost" type="button" data-close>Annuler</button>
        <button class="btn btn-primary" type="submit"><span data-submit-label>Encaisser</span></button>
      </div>
    </form>
  </div>
</div>

<script src="${ctx}/assets/js/app.js"></script>
</body>
</html>
