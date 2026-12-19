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
      <h2>Places de stationnement</h2>
      <p class="page-sub">Plan des places par parking, type et disponibilité</p>
    </div>
    <div class="page-actions">
      <button class="btn btn-primary" type="button" data-open="modal-place" data-mode="new">
        <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-plus"/></svg> Nouvelle place
      </button>
    </div>
  </div>

  <div class="card">
    <div class="toolbar">
      <form class="filters" method="get" action="${ctx}/places">
        <div class="search-field">
          <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-search"/></svg>
          <input type="search" name="q" value="<c:out value='${q}'/>" placeholder="Numéro de place…">
        </div>
        <select name="parking" class="select">
          <option value="">Tous les parkings</option>
          <c:forEach var="pk" items="${parkingList}">
            <option value="${pk.id}" ${filtreParking eq pk.id ? 'selected' : ''}>${pk.nom}</option>
          </c:forEach>
        </select>
        <select name="type" class="select">
          <option value="">Tous les types</option>
          <option value="STANDARD" ${filtreType eq 'STANDARD' ? 'selected' : ''}>Standard</option>
          <option value="HANDICAPE" ${filtreType eq 'HANDICAPE' ? 'selected' : ''}>Handicapé</option>
          <option value="ELECTRIQUE" ${filtreType eq 'ELECTRIQUE' ? 'selected' : ''}>Électrique</option>
        </select>
        <select name="statut" class="select">
          <option value="">Tous les statuts</option>
          <option value="LIBRE" ${filtreStatut eq 'LIBRE' ? 'selected' : ''}>Libre</option>
          <option value="RESERVEE" ${filtreStatut eq 'RESERVEE' ? 'selected' : ''}>Réservée</option>
          <option value="OCCUPEE" ${filtreStatut eq 'OCCUPEE' ? 'selected' : ''}>Occupée</option>
          <option value="HORS_SERVICE" ${filtreStatut eq 'HORS_SERVICE' ? 'selected' : ''}>Hors service</option>
        </select>
        <button class="btn btn-ghost" type="submit">Filtrer</button>
        <c:if test="${not empty q or not empty filtreParking or not empty filtreType or not empty filtreStatut}">
          <a class="btn btn-ghost" href="${ctx}/places">Réinitialiser</a>
        </c:if>
      </form>
      <span class="count-pill">${fn:length(places)} résultat(s)</span>
    </div>

    <div class="table-wrap">
      <table class="table" id="mainTable">
        <thead>
          <tr>
            <th class="sortable" data-type="text">Place</th>
            <th class="sortable" data-type="text">Parking</th>
            <th class="sortable" data-type="text">Type</th>
            <th class="sortable" data-type="text">Statut</th>
            <th class="actions-th">Actions</th>
          </tr>
        </thead>
        <tbody>
        <c:forEach var="pl" items="${places}">
          <tr>
            <td>
              <div class="cell-user">
                <span class="place-chip">${pl.numeroPlace}</span>
              </div>
            </td>
            <td><strong>${pl.parking.nom}</strong><br><em class="muted">${pl.parking.ville}</em></td>
            <td>
              <span class="badge ${pl.typePlace.name() eq 'HANDICAPE' ? 'badge-purple' : pl.typePlace.name() eq 'ELECTRIQUE' ? 'badge-success' : 'badge-muted'}">
                  ${pl.typePlace.name() eq 'STANDARD' ? 'Standard' : pl.typePlace.name() eq 'HANDICAPE' ? 'Handicapé' : 'Électrique'}
              </span>
            </td>
            <td><span class="${app:badge(pl.statut.name())}">${pl.statut.name() eq 'LIBRE' ? 'Libre' : pl.statut.name() eq 'RESERVEE' ? 'Réservée' : pl.statut.name() eq 'OCCUPEE' ? 'Occupée' : 'Hors service'}</span></td>
            <td class="actions">
              <button class="icon-btn icon-btn-sm" title="Modifier"
                      data-open="modal-place" data-mode="edit" data-id="${pl.id}"
                      data-numero_place="${pl.numeroPlace}" data-id_parking="${pl.parking.id}"
                      data-type_place="${pl.typePlace.name()}" data-statut="${pl.statut.name()}">
                <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-edit"/></svg>
              </button>
              <form class="inline-form" method="post" action="${ctx}/places"
                    data-confirm="Supprimer la place ${pl.numeroPlace} (${pl.parking.nom}) ?">
                <input type="hidden" name="action" value="delete">
                <input type="hidden" name="id" value="${pl.id}">
                <button class="icon-btn icon-btn-sm icon-btn-danger" title="Supprimer" type="submit">
                  <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-trash"/></svg>
                </button>
              </form>
            </td>
          </tr>
        </c:forEach>
        <c:if test="${empty places}">
          <tr><td colspan="5" class="empty-cell">
            <div class="empty">
              <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-place"/></svg>
              <p>Aucune place trouvée.</p>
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

<!-- ============ MODAL PLACE ============ -->
<div class="modal-overlay" id="modal-place" hidden>
  <div class="modal" role="dialog" aria-modal="true" aria-labelledby="modal-place-title">
    <div class="modal-head">
      <h3 id="modal-place-title"><span data-title-new>Nouvelle place</span><span data-title-edit hidden>Modifier la place</span></h3>
      <button class="icon-btn" type="button" data-close><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-x"/></svg></button>
    </div>
    <form method="post" action="${ctx}/places" novalidate>
      <input type="hidden" name="action" value="create" data-action-field>
      <input type="hidden" name="id" value="" data-id-field>
      <div class="modal-body">
        <div class="form-grid">
          <div class="field ${not empty errors.numero_place ? 'has-error' : ''}">
            <label for="pl-num">Numéro *</label>
            <input id="pl-num" name="numero_place" required maxlength="20" placeholder="A-12"
                   value="<c:out value='${not empty edit ? edit.numeroPlace : param.numeroPlace}'/>">
            <c:if test="${not empty errors.numero_place}"><span class="field-error">${errors.numero_place}</span></c:if>
          </div>
          <div class="field ${not empty errors.id_parking ? 'has-error' : ''}">
            <label for="pl-pk">Parking *</label>
            <select id="pl-pk" name="id_parking" required>
              <option value="">— Choisir —</option>
              <c:forEach var="pk" items="${parkingList}">
                <option value="${pk.id}"
                        ${edit.parking.id eq pk.id or param.id_parking eq pk.id ? 'selected' : ''}>${pk.nom}</option>
              </c:forEach>
            </select>
            <c:if test="${not empty errors.id_parking}"><span class="field-error">${errors.id_parking}</span></c:if>
          </div>
          <div class="field">
            <label for="pl-type">Type de place</label>
            <select id="pl-type" name="type_place">
              <option value="STANDARD" ${edit.typePlace.name() eq 'STANDARD' or param.typePlace eq 'STANDARD' or empty edit and empty param.typePlace ? 'selected' : ''}>Standard</option>
              <option value="HANDICAPE" ${edit.typePlace.name() eq 'HANDICAPE' or param.typePlace eq 'HANDICAPE' ? 'selected' : ''}>Handicapé</option>
              <option value="ELECTRIQUE" ${edit.typePlace.name() eq 'ELECTRIQUE' or param.typePlace eq 'ELECTRIQUE' ? 'selected' : ''}>Électrique</option>
            </select>
          </div>
          <div class="field">
            <label for="pl-statut">Statut</label>
            <select id="pl-statut" name="statut">
              <option value="LIBRE" ${edit.statut.name() eq 'LIBRE' or param.statut eq 'LIBRE' or empty edit and empty param.statut ? 'selected' : ''}>Libre</option>
              <option value="HORS_SERVICE" ${edit.statut.name() eq 'HORS_SERVICE' or param.statut eq 'HORS_SERVICE' ? 'selected' : ''}>Hors service</option>
              <option value="OCCUPEE" ${edit.statut.name() eq 'OCCUPEE' or param.statut eq 'OCCUPEE' ? 'selected' : ''}>Occupée</option>
            </select>
            <span class="field-hint">Le statut « Réservée / Occupée » est géré automatiquement par les réservations et le guichet.</span>
          </div>
        </div>
      </div>
      <div class="modal-foot">
        <button class="btn btn-ghost" type="button" data-close>Annuler</button>
        <button class="btn btn-primary" type="submit"><span data-submit-label>Créer la place</span></button>
      </div>
    </form>
  </div>
</div>

<script src="${ctx}/assets/js/app.js"></script>
</body>
</html>
