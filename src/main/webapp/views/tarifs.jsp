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
      <h2>Tarifs</h2>
      <p class="page-sub">Tarification horaire et journalière par parking</p>
    </div>
    <div class="page-actions">
      <button class="btn btn-primary" type="button" data-open="modal-tarif" data-mode="new">
        <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-plus"/></svg> Nouveau tarif
      </button>
    </div>
  </div>

  <div class="card">
    <div class="toolbar">
      <form class="filters" method="get" action="${ctx}/tarifs">
        <div class="search-field">
          <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-search"/></svg>
          <input type="search" name="q" value="<c:out value='${q}'/>" placeholder="Nom du tarif…">
        </div>
        <select name="parking" class="select">
          <option value="">Tous les parkings</option>
          <c:forEach var="pk" items="${parkingList}">
            <option value="${pk.id}" ${filtreParking eq pk.id ? 'selected' : ''}>${pk.nom}</option>
          </c:forEach>
        </select>
        <select name="statut" class="select">
          <option value="">Tous les statuts</option>
          <option value="ACTIF" ${filtreStatut eq 'ACTIF' ? 'selected' : ''}>Actif</option>
          <option value="INACTIF" ${filtreStatut eq 'INACTIF' ? 'selected' : ''}>Inactif</option>
        </select>
        <button class="btn btn-ghost" type="submit">Filtrer</button>
        <c:if test="${not empty q or not empty filtreParking or not empty filtreStatut}">
          <a class="btn btn-ghost" href="${ctx}/tarifs">Réinitialiser</a>
        </c:if>
      </form>
      <span class="count-pill">${fn:length(tarifs)} résultat(s)</span>
    </div>

    <div class="table-wrap">
      <table class="table" id="mainTable">
        <thead>
          <tr>
            <th class="sortable" data-type="text">Tarif</th>
            <th class="sortable" data-type="text">Parking</th>
            <th class="sortable" data-type="num">Prix / heure</th>
            <th class="sortable" data-type="num">Prix / jour</th>
            <th>Période</th>
            <th class="sortable" data-type="text">Statut</th>
            <th class="actions-th">Actions</th>
          </tr>
        </thead>
        <tbody>
        <c:forEach var="t" items="${tarifs}">
          <tr>
            <td><strong>${t.nomTarif}</strong></td>
            <td>${t.parking.nom}</td>
            <td class="num price">${app:money(t.prixHeure)}</td>
            <td class="num price">${t.prixJour != null ? app:money(t.prixJour) : '—'}</td>
            <td class="muted">${app:d(t.dateDebut)} → ${app:d(t.dateFin)}</td>
            <td><span class="${app:badge(t.statut.name())}">${t.statut.name() eq 'ACTIF' ? 'Actif' : 'Inactif'}</span></td>
            <td class="actions">
              <button class="icon-btn icon-btn-sm" title="Modifier"
                      data-open="modal-tarif" data-mode="edit" data-id="${t.id}"
                      data-nom="${t.nomTarif}" data-id_parking="${t.parking.id}"
                      data-prix_heure="${t.prixHeure}" data-prix_jour="${t.prixJour}"
                      data-date_debut="${t.dateDebut}" data-date_fin="${t.dateFin}"
                      data-statut="${t.statut.name()}">
                <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-edit"/></svg>
              </button>
              <form class="inline-form" method="post" action="${ctx}/tarifs"
                    data-confirm="Supprimer le tarif « ${t.nomTarif} » ?">
                <input type="hidden" name="action" value="delete">
                <input type="hidden" name="id" value="${t.id}">
                <button class="icon-btn icon-btn-sm icon-btn-danger" title="Supprimer" type="submit">
                  <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-trash"/></svg>
                </button>
              </form>
            </td>
          </tr>
        </c:forEach>
        <c:if test="${empty tarifs}">
          <tr><td colspan="7" class="empty-cell">
            <div class="empty">
              <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-tag"/></svg>
              <p>Aucun tarif configuré.</p>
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

<!-- ============ MODAL TARIF ============ -->
<div class="modal-overlay" id="modal-tarif" hidden>
  <div class="modal" role="dialog" aria-modal="true" aria-labelledby="modal-tarif-title">
    <div class="modal-head">
      <h3 id="modal-tarif-title"><span data-title-new>Nouveau tarif</span><span data-title-edit hidden>Modifier le tarif</span></h3>
      <button class="icon-btn" type="button" data-close><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-x"/></svg></button>
    </div>
    <form method="post" action="${ctx}/tarifs" novalidate>
      <input type="hidden" name="action" value="create" data-action-field>
      <input type="hidden" name="id" value="" data-id-field>
      <div class="modal-body">
        <div class="form-grid">
          <div class="field ${not empty errors.nom_tarif ? 'has-error' : ''}">
            <label for="t-nom">Nom du tarif *</label>
            <input id="t-nom" name="nom_tarif" required maxlength="100" placeholder="Tarif standard"
                   value="<c:out value='${not empty edit ? edit.nomTarif : param.nom_tarif}'/>">
            <c:if test="${not empty errors.nom_tarif}"><span class="field-error">${errors.nom_tarif}</span></c:if>
          </div>
          <div class="field ${not empty errors.id_parking ? 'has-error' : ''}">
            <label for="t-pk">Parking *</label>
            <select id="t-pk" name="id_parking" required>
              <option value="">— Choisir —</option>
              <c:forEach var="pk" items="${parkingList}">
                <option value="${pk.id}"
                        ${edit.parking.id eq pk.id or param.id_parking eq pk.id ? 'selected' : ''}>${pk.nom}</option>
              </c:forEach>
            </select>
            <c:if test="${not empty errors.id_parking}"><span class="field-error">${errors.id_parking}</span></c:if>
          </div>
          <div class="field ${not empty errors.prix_heure ? 'has-error' : ''}">
            <label for="t-ph">Prix de l'heure (DH) *</label>
            <input id="t-ph" type="number" step="0.01" min="0" name="prix_heure" required placeholder="10.00"
                   value="<c:out value='${not empty edit ? edit.prixHeure : param.prix_heure}'/>">
            <c:if test="${not empty errors.prix_heure}"><span class="field-error">${errors.prix_heure}</span></c:if>
          </div>
          <div class="field ${not empty errors.prix_jour ? 'has-error' : ''}">
            <label for="t-pj">Prix du jour (DH)</label>
            <input id="t-pj" type="number" step="0.01" min="0" name="prix_jour" placeholder="80.00"
                   value="<c:out value='${not empty edit ? edit.prixJour : param.prix_jour}'/>">
            <span class="field-hint">Doit être ≥ 24 × le prix de l'heure.</span>
            <c:if test="${not empty errors.prix_jour}"><span class="field-error">${errors.prix_jour}</span></c:if>
          </div>
          <div class="field ${not empty errors.date_debut ? 'has-error' : ''}">
            <label for="t-dd">Début de validité *</label>
            <input id="t-dd" type="date" name="date_debut" required
                   value="${not empty edit ? edit.dateDebut : param.date_debut}">
            <c:if test="${not empty errors.date_debut}"><span class="field-error">${errors.date_debut}</span></c:if>
          </div>
          <div class="field ${not empty errors.date_fin ? 'has-error' : ''}">
            <label for="t-df">Fin de validité *</label>
            <input id="t-df" type="date" name="date_fin" required
                   value="${not empty edit ? edit.dateFin : param.date_fin}">
            <c:if test="${not empty errors.date_fin}"><span class="field-error">${errors.date_fin}</span></c:if>
          </div>
          <div class="field field-full">
            <label for="t-statut">Statut</label>
            <select id="t-statut" name="statut">
              <option value="ACTIF" ${edit.statut.name() eq 'ACTIF' or param.statut eq 'ACTIF' or empty edit and empty param.statut ? 'selected' : ''}>Actif</option>
              <option value="INACTIF" ${edit.statut.name() eq 'INACTIF' or param.statut eq 'INACTIF' ? 'selected' : ''}>Inactif</option>
            </select>
          </div>
        </div>
      </div>
      <div class="modal-foot">
        <button class="btn btn-ghost" type="button" data-close>Annuler</button>
        <button class="btn btn-primary" type="submit"><span data-submit-label>Enregistrer le tarif</span></button>
      </div>
    </form>
  </div>
</div>

<script src="${ctx}/assets/js/app.js"></script>
</body>
</html>
