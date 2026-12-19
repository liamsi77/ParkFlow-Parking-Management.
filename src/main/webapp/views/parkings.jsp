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
      <h2>Parkings</h2>
      <p class="page-sub">Sites gérés, capacité et horaires d'ouverture</p>
    </div>
    <div class="page-actions">
      <button class="btn btn-primary" type="button" data-open="modal-parking" data-mode="new">
        <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-plus"/></svg> Nouveau parking
      </button>
    </div>
  </div>

  <div class="card">
    <div class="toolbar">
      <form class="filters" method="get" action="${ctx}/parkings">
        <div class="search-field">
          <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-search"/></svg>
          <input type="search" name="q" value="<c:out value='${q}'/>" placeholder="Nom, adresse, ville…">
        </div>
        <select name="statut" class="select">
          <option value="">Tous les statuts</option>
          <option value="OUVERT" ${filtreStatut eq 'OUVERT' ? 'selected' : ''}>Ouvert</option>
          <option value="FERME" ${filtreStatut eq 'FERME' ? 'selected' : ''}>Fermé</option>
          <option value="MAINTENANCE" ${filtreStatut eq 'MAINTENANCE' ? 'selected' : ''}>Maintenance</option>
        </select>
        <button class="btn btn-ghost" type="submit">Filtrer</button>
        <c:if test="${not empty q or not empty filtreStatut}">
          <a class="btn btn-ghost" href="${ctx}/parkings">Réinitialiser</a>
        </c:if>
      </form>
      <span class="count-pill">${fn:length(parkings)} résultat(s)</span>
    </div>

    <div class="table-wrap">
      <table class="table" id="mainTable">
        <thead>
          <tr>
            <th class="sortable" data-type="text">Parking</th>
            <th class="sortable" data-type="text">Ville</th>
            <th class="sortable" data-type="num">Capacité</th>
            <th>Horaires</th>
            <th class="sortable" data-type="text">Statut</th>
            <th class="actions-th">Actions</th>
          </tr>
        </thead>
        <tbody>
        <c:forEach var="p" items="${parkings}">
          <tr>
            <td>
              <div class="cell-stack">
                <strong>${p.nom}</strong>
                <em>${p.adresse}</em>
              </div>
            </td>
            <td>${p.ville}</td>
            <td class="num">${p.capacite} places</td>
            <td>
              <c:choose>
                <c:when test="${p.heureOuverture != null and p.heureFermeture != null}">
                  ${app:t(p.heureOuverture)} – ${app:t(p.heureFermeture)}
                </c:when>
                <c:otherwise>24 h / 24</c:otherwise>
              </c:choose>
            </td>
            <td><span class="${app:badge(p.statut.name())}">${p.statut.name() eq 'OUVERT' ? 'Ouvert' : p.statut.name() eq 'FERME' ? 'Fermé' : 'Maintenance'}</span></td>
            <td class="actions">
              <button class="icon-btn icon-btn-sm" title="Modifier"
                      data-open="modal-parking" data-mode="edit" data-id="${p.id}"
                      data-nom="${p.nom}" data-adresse="${p.adresse}" data-ville="${p.ville}"
                      data-capacite="${p.capacite}" data-statut="${p.statut.name()}"
                      data-heure_ouverture="${p.heureOuverture != null ? app:t(p.heureOuverture) : ''}"
                      data-heure_fermeture="${p.heureFermeture != null ? app:t(p.heureFermeture) : ''}"
                      data-description="${p.description}">
                <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-edit"/></svg>
              </button>
              <form class="inline-form" method="post" action="${ctx}/parkings"
                    data-confirm="Supprimer le parking « ${p.nom} » ? Ses places et tarifs rattachés deviendront incohérents.">
                <input type="hidden" name="action" value="delete">
                <input type="hidden" name="id" value="${p.id}">
                <button class="icon-btn icon-btn-sm icon-btn-danger" title="Supprimer" type="submit">
                  <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-trash"/></svg>
                </button>
              </form>
            </td>
          </tr>
        </c:forEach>
        <c:if test="${empty parkings}">
          <tr><td colspan="6" class="empty-cell">
            <div class="empty">
              <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-building"/></svg>
              <p>Aucun parking trouvé.</p>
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

<!-- ============ MODAL PARKING ============ -->
<div class="modal-overlay" id="modal-parking" hidden>
  <div class="modal" role="dialog" aria-modal="true" aria-labelledby="modal-parking-title">
    <div class="modal-head">
      <h3 id="modal-parking-title"><span data-title-new>Nouveau parking</span><span data-title-edit hidden>Modifier le parking</span></h3>
      <button class="icon-btn" type="button" data-close><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-x"/></svg></button>
    </div>
    <form method="post" action="${ctx}/parkings" novalidate>
      <input type="hidden" name="action" value="create" data-action-field>
      <input type="hidden" name="id" value="" data-id-field>
      <div class="modal-body">
        <div class="form-grid">
          <div class="field field-full ${not empty errors.nom ? 'has-error' : ''}">
            <label for="p-nom">Nom du parking *</label>
            <input id="p-nom" name="nom" required maxlength="150" placeholder="Parking Atlas Centre"
                   value="<c:out value='${not empty edit ? edit.nom : param.nom}'/>">
            <c:if test="${not empty errors.nom}"><span class="field-error">${errors.nom}</span></c:if>
          </div>
          <div class="field field-full ${not empty errors.adresse ? 'has-error' : ''}">
            <label for="p-adr">Adresse *</label>
            <input id="p-adr" name="adresse" required maxlength="255" placeholder="12, avenue Hassan II"
                   value="<c:out value='${not empty edit ? edit.adresse : param.adresse}'/>">
            <c:if test="${not empty errors.adresse}"><span class="field-error">${errors.adresse}</span></c:if>
          </div>
          <div class="field ${not empty errors.ville ? 'has-error' : ''}">
            <label for="p-ville">Ville *</label>
            <input id="p-ville" name="ville" required maxlength="100" placeholder="Casablanca"
                   value="<c:out value='${not empty edit ? edit.ville : param.ville}'/>">
            <c:if test="${not empty errors.ville}"><span class="field-error">${errors.ville}</span></c:if>
          </div>
          <div class="field ${not empty errors.capacite ? 'has-error' : ''}">
            <label for="p-cap">Capacité (places) *</label>
            <input id="p-cap" type="number" name="capacite" required min="1" max="10000" placeholder="120"
                   value="<c:out value='${not empty edit ? edit.capacite : param.capacite}'/>">
            <c:if test="${not empty errors.capacite}"><span class="field-error">${errors.capacite}</span></c:if>
          </div>
          <div class="field ${not empty errors.heure_ouverture ? 'has-error' : ''}">
            <label for="p-ho">Heure d'ouverture</label>
            <input id="p-ho" type="time" name="heure_ouverture"
                   value="${edit.heureOuverture != null ? app:t(edit.heureOuverture) : param.heureOuverture}">
            <c:if test="${not empty errors.heure_ouverture}"><span class="field-error">${errors.heure_ouverture}</span></c:if>
          </div>
          <div class="field ${not empty errors.heure_fermeture ? 'has-error' : ''}">
            <label for="p-hf">Heure de fermeture</label>
            <input id="p-hf" type="time" name="heure_fermeture"
                   value="${edit.heureFermeture != null ? app:t(edit.heureFermeture) : param.heureFermeture}">
            <c:if test="${not empty errors.heure_fermeture}"><span class="field-error">${errors.heure_fermeture}</span></c:if>
          </div>
          <div class="field field-full">
            <label for="p-statut">Statut</label>
            <select id="p-statut" name="statut">
              <option value="OUVERT" ${edit.statut.name() eq 'OUVERT' or param.statut eq 'OUVERT' or empty edit and empty param.statut ? 'selected' : ''}>Ouvert</option>
              <option value="FERME" ${edit.statut.name() eq 'FERME' or param.statut eq 'FERME' ? 'selected' : ''}>Fermé</option>
              <option value="MAINTENANCE" ${edit.statut.name() eq 'MAINTENANCE' or param.statut eq 'MAINTENANCE' ? 'selected' : ''}>Maintenance</option>
            </select>
          </div>
          <div class="field field-full">
            <label for="p-desc">Description</label>
            <textarea id="p-desc" name="description" rows="3" maxlength="1000"
                      placeholder="Parking couvert, 2 niveaux, surveillance 24/7…"><c:out value="${not empty edit ? edit.description : param.description}"/></textarea>
          </div>
        </div>
      </div>
      <div class="modal-foot">
        <button class="btn btn-ghost" type="button" data-close>Annuler</button>
        <button class="btn btn-primary" type="submit"><span data-submit-label>Créer le parking</span></button>
      </div>
    </form>
  </div>
</div>

<script src="${ctx}/assets/js/app.js"></script>
</body>
</html>
