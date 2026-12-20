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
      <h2>Abonnements</h2>
      <p class="page-sub">Formules hebdomadaires, mensuelles et annuelles — stationnement gratuit sur le parking couvert</p>
    </div>
    <c:if test="${sessionScope.user.role ne 'CLIENT'}">
      <div class="page-actions">
        <button class="btn btn-primary" type="button" data-open="modal-abonnement" data-mode="new">
          <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-plus"/></svg> Nouvel abonnement
        </button>
      </div>
    </c:if>
  </div>

  <div class="card">
    <div class="toolbar">
      <form class="filters" method="get" action="${ctx}/abonnements">
        <div class="search-field">
          <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-search"/></svg>
          <input type="search" name="q" value="<c:out value='${q}'/>" placeholder="Client, parking…">
        </div>
        <select name="type" class="select">
          <option value="">Tous les types</option>
          <option value="HEBDOMADAIRE" ${filtreType eq 'HEBDOMADAIRE' ? 'selected' : ''}>Hebdomadaire</option>
          <option value="MENSUEL" ${filtreType eq 'MENSUEL' ? 'selected' : ''}>Mensuel</option>
          <option value="ANNUEL" ${filtreType eq 'ANNUEL' ? 'selected' : ''}>Annuel</option>
        </select>
        <select name="statut" class="select">
          <option value="">Tous les statuts</option>
          <option value="ACTIF" ${filtreStatut eq 'ACTIF' ? 'selected' : ''}>Actif</option>
          <option value="EXPIRE" ${filtreStatut eq 'EXPIRE' ? 'selected' : ''}>Expiré</option>
          <option value="ANNULE" ${filtreStatut eq 'ANNULE' ? 'selected' : ''}>Annulé</option>
        </select>
        <c:if test="${sessionScope.user.role ne 'CLIENT'}">
          <select name="parking" class="select">
            <option value="">Tous les parkings</option>
            <c:forEach var="pk" items="${parkingList}">
              <option value="${pk.id}" ${filtreParking eq pk.id ? 'selected' : ''}>${pk.nom}</option>
            </c:forEach>
          </select>
        </c:if>
        <button class="btn btn-ghost" type="submit">Filtrer</button>
        <c:if test="${not empty q or not empty filtreType or not empty filtreStatut or not empty filtreParking}">
          <a class="btn btn-ghost" href="${ctx}/abonnements">Réinitialiser</a>
        </c:if>
      </form>
      <span class="count-pill">${fn:length(abonnements)} résultat(s)</span>
    </div>

    <div class="table-wrap">
      <table class="table" id="mainTable">
        <thead>
          <tr>
            <th class="sortable" data-type="text">Client</th>
            <th class="sortable" data-type="text">Parking</th>
            <th class="sortable" data-type="text">Type</th>
            <th>Période</th>
            <th class="sortable" data-type="num">Prix</th>
            <th class="sortable" data-type="text">Statut</th>
            <th class="actions-th">Actions</th>
          </tr>
        </thead>
        <tbody>
        <c:forEach var="a" items="${abonnements}">
          <tr>
            <td>
              <div class="cell-user cell-user-xs">
                <span class="avatar avatar-sm">${app:initials(a.client.nom, a.client.prenom)}</span>
                <div><strong>${a.client.prenom} ${a.client.nom}</strong></div>
              </div>
            </td>
            <td>${a.parking.nom}</td>
            <td><span class="badge badge-purple">${a.typeLibelle}</span></td>
            <td class="muted">${app:d(a.dateDebut)} → ${app:d(a.dateFin)}</td>
            <td class="num price">${app:money(a.prix)}</td>
            <td>
              <span class="${app:badge(a.statut.name())}">${a.statut.name() eq 'ACTIF' ? 'Actif' : a.statut.name() eq 'EXPIRE' ? 'Expiré' : 'Annulé'}</span>
              <c:if test="${a.statut.name() eq 'ACTIF'}">
                <br><em class="muted">valide jusqu'au ${app:d(a.dateFin)}</em>
              </c:if>
            </td>
            <td class="actions">
              <c:if test="${sessionScope.user.role ne 'CLIENT'}">
                <button class="icon-btn icon-btn-sm" title="Modifier"
                        data-open="modal-abonnement" data-mode="edit" data-id="${a.id}"
                        data-id_utilisateur="${a.client.id}" data-id_parking="${a.parking.id}"
                        data-type_abonnement="${a.typeAbonnement.name()}"
                        data-date_debut="${a.dateDebut}" data-date_fin="${a.dateFin}"
                        data-prix="${a.prix}" data-statut="${a.statut.name()}">
                  <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-edit"/></svg>
                </button>
                <c:if test="${a.statut.name() eq 'ACTIF'}">
                  <form class="inline-form" method="post" action="${ctx}/abonnements"
                        data-confirm="Annuler l'abonnement de ${a.client.prenom} ${a.client.nom} ?">
                    <input type="hidden" name="action" value="cancel">
                    <input type="hidden" name="id" value="${a.id}">
                    <button class="icon-btn icon-btn-sm icon-btn-warning" title="Annuler" type="submit">
                      <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-x"/></svg>
                    </button>
                  </form>
                </c:if>
                <form class="inline-form" method="post" action="${ctx}/abonnements"
                      data-confirm="Supprimer définitivement cet abonnement ?">
                  <input type="hidden" name="action" value="delete">
                  <input type="hidden" name="id" value="${a.id}">
                  <button class="icon-btn icon-btn-sm icon-btn-danger" title="Supprimer" type="submit">
                    <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-trash"/></svg>
                  </button>
                </form>
              </c:if>
            </td>
          </tr>
        </c:forEach>
        <c:if test="${empty abonnements}">
          <tr><td colspan="7" class="empty-cell">
            <div class="empty">
              <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-ticket"/></svg>
              <p>Aucun abonnement.</p>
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

<!-- ============ MODAL ABONNEMENT ============ -->
<c:if test="${sessionScope.user.role ne 'CLIENT'}">
<div class="modal-overlay" id="modal-abonnement" hidden>
  <div class="modal" role="dialog" aria-modal="true" aria-labelledby="modal-abonnement-title">
    <div class="modal-head">
      <h3 id="modal-abonnement-title"><span data-title-new>Nouvel abonnement</span><span data-title-edit hidden>Modifier l'abonnement</span></h3>
      <button class="icon-btn" type="button" data-close><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-x"/></svg></button>
    </div>
    <form method="post" action="${ctx}/abonnements" novalidate>
      <input type="hidden" name="action" value="create" data-action-field>
      <input type="hidden" name="id" value="" data-id-field>
      <div class="modal-body">
        <div class="form-grid">
          <div class="field ${not empty errors.id_utilisateur ? 'has-error' : ''}">
            <label for="ab-client">Client *</label>
            <select id="ab-client" name="id_utilisateur" required>
              <option value="">— Choisir —</option>
              <c:forEach var="cu" items="${clientList}">
                <option value="${cu.id}"
                        ${edit.client.id eq cu.id or param.id_utilisateur eq cu.id ? 'selected' : ''}><c:out value="${cu.prenom} ${cu.nom} — ${cu.email}"/></option>
              </c:forEach>
            </select>
            <c:if test="${not empty errors.id_utilisateur}"><span class="field-error"><c:out value="${errors.id_utilisateur}"/></span></c:if>
          </div>
          <div class="field ${not empty errors.id_parking ? 'has-error' : ''}">
            <label for="ab-pk">Parking *</label>
            <select id="ab-pk" name="id_parking" required>
              <option value="">— Choisir —</option>
              <c:forEach var="pk" items="${parkingList}">
                <option value="${pk.id}"
                        ${edit.parking.id eq pk.id or param.id_parking eq pk.id ? 'selected' : ''}><c:out value="${pk.nom}"/></option>
              </c:forEach>
            </select>
            <c:if test="${not empty errors.id_parking}"><span class="field-error"><c:out value="${errors.id_parking}"/></span></c:if>
          </div>
          <div class="field ${not empty errors.type_abonnement ? 'has-error' : ''}">
            <label for="ab-type">Type *</label>
            <select id="ab-type" name="type_abonnement" required>
              <option value="">— Choisir —</option>
              <option value="HEBDOMADAIRE" ${edit.typeAbonnement.name() eq 'HEBDOMADAIRE' or param.type_abonnement eq 'HEBDOMADAIRE' ? 'selected' : ''}>Hebdomadaire (7 jours)</option>
              <option value="MENSUEL" ${edit.typeAbonnement.name() eq 'MENSUEL' or param.type_abonnement eq 'MENSUEL' ? 'selected' : ''}>Mensuel (31 jours)</option>
              <option value="ANNUEL" ${edit.typeAbonnement.name() eq 'ANNUEL' or param.type_abonnement eq 'ANNUEL' ? 'selected' : ''}>Annuel (366 jours)</option>
            </select>
            <c:if test="${not empty errors.type_abonnement}"><span class="field-error"><c:out value="${errors.type_abonnement}"/></span></c:if>
          </div>
          <div class="field ${not empty errors.prix ? 'has-error' : ''}">
            <label for="ab-prix">Prix (DH) *</label>
            <input id="ab-prix" type="number" step="0.01" min="0" name="prix" required placeholder="300.00"
                   value="<c:out value='${not empty edit ? edit.prix : param.prix}'/>">
            <c:if test="${not empty errors.prix}"><span class="field-error"><c:out value="${errors.prix}"/></span></c:if>
          </div>
          <div class="field ${not empty errors.date_debut ? 'has-error' : ''}">
            <label for="ab-dd">Début *</label>
            <input id="ab-dd" type="date" name="date_debut" required
                   value="<c:out value='${not empty edit ? edit.dateDebut : param.date_debut}'/>">
            <c:if test="${not empty errors.date_debut}"><span class="field-error"><c:out value="${errors.date_debut}"/></span></c:if>
          </div>
          <div class="field ${not empty errors.date_fin ? 'has-error' : ''}">
            <label for="ab-df">Fin *</label>
            <input id="ab-df" type="date" name="date_fin" required
                   value="<c:out value='${not empty edit ? edit.dateFin : param.date_fin}'/>">
            <c:if test="${not empty errors.date_fin}"><span class="field-error"><c:out value="${errors.date_fin}"/></span></c:if>
          </div>
          <div class="field field-full">
            <label for="ab-statut">Statut</label>
            <select id="ab-statut" name="statut">
              <option value="ACTIF" ${edit.statut.name() eq 'ACTIF' or param.statut eq 'ACTIF' or empty edit and empty param.statut ? 'selected' : ''}>Actif</option>
              <option value="EXPIRE" ${edit.statut.name() eq 'EXPIRE' or param.statut eq 'EXPIRE' ? 'selected' : ''}>Expiré</option>
              <option value="ANNULE" ${edit.statut.name() eq 'ANNULE' or param.statut eq 'ANNULE' ? 'selected' : ''}>Annulé</option>
            </select>
          </div>
        </div>
        <div class="info-strip">
          <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-info"/></svg>
          <span>Un abonnement actif rend les sorties gratuites sur le parking concerné
            (durée illimitée pendant la période de validité).</span>
        </div>
      </div>
      <div class="modal-foot">
        <button class="btn btn-ghost" type="button" data-close>Annuler</button>
        <button class="btn btn-primary" type="submit"><span data-submit-label>Enregistrer l'abonnement</span></button>
      </div>
    </form>
  </div>
</div>
</c:if>

<script src="${ctx}/assets/js/app.js"></script>
</body>
</html>
