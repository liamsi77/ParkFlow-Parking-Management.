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
      <h2>Véhicules</h2>
      <p class="page-sub">${isClient ? 'Vos véhicules enregistrés' : 'Flotte de tous les clients'}</p>
    </div>
    <div class="page-actions">
      <button class="btn btn-primary" type="button" data-open="modal-vehicule" data-mode="new">
        <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-plus"/></svg> Nouveau véhicule
      </button>
    </div>
  </div>

  <div class="card">
    <div class="toolbar">
      <form class="filters" method="get" action="${ctx}/vehicules">
        <div class="search-field">
          <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-search"/></svg>
          <input type="search" name="q" value="<c:out value='${q}'/>" placeholder="Plaque, marque, modèle…">
        </div>
        <select name="type" class="select">
          <option value="">Tous les types</option>
          <option value="VOITURE" ${filtreType eq 'VOITURE' ? 'selected' : ''}>Voiture</option>
          <option value="MOTO" ${filtreType eq 'MOTO' ? 'selected' : ''}>Moto</option>
          <option value="CAMION" ${filtreType eq 'CAMION' ? 'selected' : ''}>Camion</option>
          <option value="AUTRE" ${filtreType eq 'AUTRE' ? 'selected' : ''}>Autre</option>
        </select>
        <c:if test="${not isClient}">
          <select name="proprietaire" class="select">
            <option value="">Tous les propriétaires</option>
            <c:forEach var="cu" items="${userList}">
              <option value="${cu.id}" ${filtreProprietaire eq cu.id ? 'selected' : ''}>${cu.prenom} ${cu.nom}</option>
            </c:forEach>
          </select>
        </c:if>
        <button class="btn btn-ghost" type="submit">Filtrer</button>
        <c:if test="${not empty q or not empty filtreType or not empty filtreProprietaire}">
          <a class="btn btn-ghost" href="${ctx}/vehicules">Réinitialiser</a>
        </c:if>
      </form>
      <span class="count-pill">${fn:length(vehicules)} résultat(s)</span>
    </div>

    <div class="table-wrap">
      <table class="table" id="mainTable">
        <thead>
          <tr>
            <th class="sortable" data-type="text">Immatriculation</th>
            <th class="sortable" data-type="text">Véhicule</th>
            <th class="sortable" data-type="text">Type</th>
            <c:if test="${not isClient}">
              <th class="sortable" data-type="text">Propriétaire</th>
            </c:if>
            <th class="actions-th">Actions</th>
          </tr>
        </thead>
        <tbody>
        <c:forEach var="v" items="${vehicules}">
          <tr>
            <td><span class="plate">${v.immatriculation}</span></td>
            <td>
              <div class="cell-stack">
                <strong>${empty v.marque ? '—' : v.marque} ${v.modele}</strong>
                <em class="muted">${empty v.couleur ? '' : v.couleur}</em>
              </div>
            </td>
            <td>
              <span class="badge ${v.typeVehicule.name() eq 'MOTO' ? 'badge-purple' : v.typeVehicule.name() eq 'CAMION' ? 'badge-warning' : 'badge-info'}">
                  ${v.typeVehicule.name() eq 'VOITURE' ? 'Voiture' : v.typeVehicule.name() eq 'MOTO' ? 'Moto' : v.typeVehicule.name() eq 'CAMION' ? 'Camion' : 'Autre'}
              </span>
            </td>
            <c:if test="${not isClient}">
              <td>
                <div class="cell-user cell-user-xs">
                  <span class="avatar avatar-sm">${app:initials(v.proprietaire.nom, v.proprietaire.prenom)}</span>
                  <div><strong>${v.proprietaire.prenom} ${v.proprietaire.nom}</strong></div>
                </div>
              </td>
            </c:if>
            <td class="actions">
              <button class="icon-btn icon-btn-sm" title="Modifier"
                      data-open="modal-vehicule" data-mode="edit" data-id="${v.id}"
                      data-immatriculation="${v.immatriculation}" data-marque="${v.marque}"
                      data-modele="${v.modele}" data-couleur="${v.couleur}"
                      data-type_vehicule="${v.typeVehicule.name()}" data-id_utilisateur="${v.proprietaire.id}">
                <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-edit"/></svg>
              </button>
              <form class="inline-form" method="post" action="${ctx}/vehicules"
                    data-confirm="Supprimer le véhicule ${v.immatriculation} ?">
                <input type="hidden" name="action" value="delete">
                <input type="hidden" name="id" value="${v.id}">
                <button class="icon-btn icon-btn-sm icon-btn-danger" title="Supprimer" type="submit">
                  <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-trash"/></svg>
                </button>
              </form>
            </td>
          </tr>
        </c:forEach>
        <c:if test="${empty vehicules}">
          <tr><td colspan="5" class="empty-cell">
            <div class="empty">
              <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-car"/></svg>
              <p>Aucun véhicule enregistré.</p>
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

<!-- ============ MODAL VEHICULE ============ -->
<div class="modal-overlay" id="modal-vehicule" hidden>
  <div class="modal" role="dialog" aria-modal="true" aria-labelledby="modal-vehicule-title">
    <div class="modal-head">
      <h3 id="modal-vehicule-title"><span data-title-new>Nouveau véhicule</span><span data-title-edit hidden>Modifier le véhicule</span></h3>
      <button class="icon-btn" type="button" data-close><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-x"/></svg></button>
    </div>
    <form method="post" action="${ctx}/vehicules" novalidate>
      <input type="hidden" name="action" value="create" data-action-field>
      <input type="hidden" name="id" value="" data-id-field>
      <div class="modal-body">
        <div class="form-grid">
          <div class="field ${not empty errors.immatriculation ? 'has-error' : ''}">
            <label for="v-immat">Immatriculation *</label>
            <input id="v-immat" name="immatriculation" required maxlength="30" placeholder="12345-A-6"
                   value="<c:out value='${not empty edit ? edit.immatriculation : param.immatriculation}'/>">
            <c:if test="${not empty errors.immatriculation}"><span class="field-error">${errors.immatriculation}</span></c:if>
          </div>
          <div class="field">
            <label for="v-type">Type</label>
            <select id="v-type" name="type_vehicule">
              <option value="VOITURE" ${edit.typeVehicule.name() eq 'VOITURE' or param.type_vehicule eq 'VOITURE' or empty edit and empty param.type_vehicule ? 'selected' : ''}>Voiture</option>
              <option value="MOTO" ${edit.typeVehicule.name() eq 'MOTO' or param.type_vehicule eq 'MOTO' ? 'selected' : ''}>Moto</option>
              <option value="CAMION" ${edit.typeVehicule.name() eq 'CAMION' or param.type_vehicule eq 'CAMION' ? 'selected' : ''}>Camion</option>
              <option value="AUTRE" ${edit.typeVehicule.name() eq 'AUTRE' or param.type_vehicule eq 'AUTRE' ? 'selected' : ''}>Autre</option>
            </select>
          </div>
          <div class="field ${not empty errors.marque ? 'has-error' : ''}">
            <label for="v-marque">Marque</label>
            <input id="v-marque" name="marque" maxlength="100" placeholder="Renault"
                   value="<c:out value='${not empty edit ? edit.marque : param.marque}'/>">
            <c:if test="${not empty errors.marque}"><span class="field-error">${errors.marque}</span></c:if>
          </div>
          <div class="field ${not empty errors.modele ? 'has-error' : ''}">
            <label for="v-modele">Modèle</label>
            <input id="v-modele" name="modele" maxlength="100" placeholder="Clio"
                   value="<c:out value='${not empty edit ? edit.modele : param.modele}'/>">
            <c:if test="${not empty errors.modele}"><span class="field-error">${errors.modele}</span></c:if>
          </div>
          <div class="field ${not empty errors.couleur ? 'has-error' : ''}">
            <label for="v-couleur">Couleur</label>
            <input id="v-couleur" name="couleur" maxlength="50" placeholder="Gris"
                   value="<c:out value='${not empty edit ? edit.couleur : param.couleur}'/>">
            <c:if test="${not empty errors.couleur}"><span class="field-error">${errors.couleur}</span></c:if>
          </div>
          <c:choose>
            <c:when test="${isClient}">
              <input type="hidden" name="id_utilisateur" value="${sessionScope.user.id}">
            </c:when>
            <c:otherwise>
            <div class="field ${not empty errors.id_utilisateur ? 'has-error' : ''}">
              <label for="v-props">Propriétaire *</label>
              <select id="v-props" name="id_utilisateur" required>
                <option value="">— Choisir —</option>
                <c:forEach var="cu" items="${userList}">
                  <option value="${cu.id}"
                          ${edit.proprietaire.id eq cu.id or param.id_utilisateur eq cu.id ? 'selected' : ''}>${cu.prenom} ${cu.nom}</option>
                </c:forEach>
              </select>
              <c:if test="${not empty errors.id_utilisateur}"><span class="field-error">${errors.id_utilisateur}</span></c:if>
            </div>
            </c:otherwise>
          </c:choose>
        </div>
      </div>
      <div class="modal-foot">
        <button class="btn btn-ghost" type="button" data-close>Annuler</button>
        <button class="btn btn-primary" type="submit"><span data-submit-label>Enregistrer</span></button>
      </div>
    </form>
  </div>
</div>

<script src="${ctx}/assets/js/app.js"></script>
</body>
</html>
