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
      <h2>Gestion des utilisateurs</h2>
      <p class="page-sub">Comptes administrateurs, employés et clients</p>
    </div>
    <div class="page-actions">
      <button class="btn btn-primary" type="button" data-open="modal-utilisateur" data-mode="new">
        <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-plus"/></svg> Nouvel utilisateur
      </button>
    </div>
  </div>

  <div class="card">
    <div class="toolbar">
      <form class="filters" method="get" action="${ctx}/utilisateurs">
        <div class="search-field">
          <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-search"/></svg>
          <input type="search" name="q" value="<c:out value='${q}'/>" placeholder="Nom, email, téléphone…">
        </div>
        <select name="role" class="select">
          <option value="">Tous les rôles</option>
          <option value="ADMIN" ${filtreRole eq 'ADMIN' ? 'selected' : ''}>Administrateur</option>
          <option value="EMPLOYE" ${filtreRole eq 'EMPLOYE' ? 'selected' : ''}>Employé</option>
          <option value="CLIENT" ${filtreRole eq 'CLIENT' ? 'selected' : ''}>Client</option>
        </select>
        <select name="statut" class="select">
          <option value="">Tous les statuts</option>
          <option value="ACTIF" ${filtreStatut eq 'ACTIF' ? 'selected' : ''}>Actif</option>
          <option value="INACTIF" ${filtreStatut eq 'INACTIF' ? 'selected' : ''}>Inactif</option>
        </select>
        <button class="btn btn-ghost" type="submit">Filtrer</button>
        <c:if test="${not empty q or not empty filtreRole or not empty filtreStatut}">
          <a class="btn btn-ghost" href="${ctx}/utilisateurs">Réinitialiser</a>
        </c:if>
      </form>
      <span class="count-pill">${fn:length(utilisateurs)} résultat(s)</span>
    </div>

    <div class="table-wrap">
      <table class="table" id="mainTable">
        <thead>
          <tr>
            <th class="sortable" data-type="text">Utilisateur</th>
            <th class="sortable" data-type="text">Email</th>
            <th class="sortable" data-type="text">Téléphone</th>
            <th class="sortable" data-type="text">Rôle</th>
            <th class="sortable" data-type="text">Statut</th>
            <th class="actions-th">Actions</th>
          </tr>
        </thead>
        <tbody>
        <c:forEach var="u" items="${utilisateurs}">
          <tr>
            <td>
              <div class="cell-user">
                <span class="avatar">${app:initials(u.nom, u.prenom)}</span>
                <div>
                  <strong><c:out value="${u.prenom}"/> <c:out value="${u.nom}"/></strong>
                  <em>Créé le ${app:dt(u.dateCreation)}</em>
                </div>
              </div>
            </td>
            <td><c:out value="${u.email}"/></td>
            <td><c:out value="${empty u.telephone ? '—' : u.telephone}"/></td>
            <td><span class="badge ${u.role.name() eq 'ADMIN' ? 'badge-purple' : u.role.name() eq 'EMPLOYE' ? 'badge-info' : 'badge-muted'}"><c:out value="${u.roleLabel}"/></span></td>
            <td><span class="${app:badge(u.statut.name())}">${u.statut.name() eq 'ACTIF' ? 'Actif' : 'Inactif'}</span></td>
            <td class="actions">
              <button class="icon-btn icon-btn-sm" title="Modifier"
                      data-open="modal-utilisateur" data-mode="edit" data-id="${u.id}"
                      data-nom="<c:out value='${u.nom}'/>" data-prenom="<c:out value='${u.prenom}'/>"
                      data-email="<c:out value='${u.email}'/>" data-telephone="<c:out value='${u.telephone}'/>"
                      data-role="${u.role.name()}" data-statut="${u.statut.name()}">
                <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-edit"/></svg>
              </button>
              <c:if test="${u.id ne currentUserId}">
                <form class="inline-form" method="post" action="${ctx}/utilisateurs"
                      data-confirm="Supprimer définitivement l'utilisateur « <c:out value='${u.prenom} ${u.nom}'/> » ?">
                  <input type="hidden" name="action" value="delete">
                  <input type="hidden" name="id" value="${u.id}">
                  <button class="icon-btn icon-btn-sm icon-btn-danger" title="Supprimer" type="submit">
                    <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-trash"/></svg>
                  </button>
                </form>
              </c:if>
            </td>
          </tr>
        </c:forEach>
        <c:if test="${empty utilisateurs}">
          <tr><td colspan="6" class="empty-cell">
            <div class="empty">
              <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-users"/></svg>
              <p>Aucun utilisateur ne correspond à votre recherche.</p>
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

<!-- ============ MODAL UTILISATEUR ============ -->
<div class="modal-overlay" id="modal-utilisateur" hidden>
  <div class="modal" role="dialog" aria-modal="true" aria-labelledby="modal-utilisateur-title">
    <div class="modal-head">
      <h3 id="modal-utilisateur-title"><span data-title-new>Nouvel utilisateur</span><span data-title-edit hidden>Modifier l'utilisateur</span></h3>
      <button class="icon-btn" type="button" data-close><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-x"/></svg></button>
    </div>
    <form method="post" action="${ctx}/utilisateurs" novalidate>
      <input type="hidden" name="action" value="create" data-action-field>
      <input type="hidden" name="id" value="" data-id-field>
      <div class="modal-body">
        <div class="form-grid">
          <div class="field ${not empty errors.nom ? 'has-error' : ''}">
            <label for="u-nom">Nom *</label>
            <input id="u-nom" name="nom" required maxlength="100" placeholder="El Mansouri"
                   value="<c:out value='${not empty edit ? edit.nom : param.nom}'/>">
            <c:if test="${not empty errors.nom}"><span class="field-error"><c:out value="${errors.nom}"/></span></c:if>
          </div>
          <div class="field ${not empty errors.prenom ? 'has-error' : ''}">
            <label for="u-prenom">Prénom *</label>
            <input id="u-prenom" name="prenom" required maxlength="100" placeholder="Anas"
                   value="<c:out value='${not empty edit ? edit.prenom : param.prenom}'/>">
            <c:if test="${not empty errors.prenom}"><span class="field-error"><c:out value="${errors.prenom}"/></span></c:if>
          </div>
          <div class="field ${not empty errors.email ? 'has-error' : ''}">
            <label for="u-email">Email *</label>
            <input id="u-email" type="email" name="email" required maxlength="150" placeholder="utilisateur@exemple.com"
                   value="<c:out value='${not empty edit ? edit.email : param.email}'/>">
            <c:if test="${not empty errors.email}"><span class="field-error"><c:out value="${errors.email}"/></span></c:if>
          </div>
          <div class="field ${not empty errors.telephone ? 'has-error' : ''}">
            <label for="u-tel">Téléphone</label>
            <input id="u-tel" name="telephone" maxlength="20" placeholder="06 12 34 56 78"
                   value="<c:out value='${not empty edit ? edit.telephone : param.telephone}'/>">
            <c:if test="${not empty errors.telephone}"><span class="field-error"><c:out value="${errors.telephone}"/></span></c:if>
          </div>
          <div class="field ${not empty errors.role ? 'has-error' : ''}">
            <label for="u-role">Rôle *</label>
            <select id="u-role" name="role" required>
              <option value="">— Choisir —</option>
              <option value="ADMIN" ${edit.role.name() eq 'ADMIN' or param.role eq 'ADMIN' ? 'selected' : ''}>Administrateur</option>
              <option value="EMPLOYE" ${edit.role.name() eq 'EMPLOYE' or param.role eq 'EMPLOYE' ? 'selected' : ''}>Employé</option>
              <option value="CLIENT" ${edit.role.name() eq 'CLIENT' or param.role eq 'CLIENT' ? 'selected' : ''}>Client</option>
            </select>
            <c:if test="${not empty errors.role}"><span class="field-error"><c:out value="${errors.role}"/></span></c:if>
          </div>
          <div class="field ${not empty errors.statut ? 'has-error' : ''}">
            <label for="u-statut">Statut</label>
            <select id="u-statut" name="statut">
              <option value="ACTIF" ${edit.statut.name() eq 'ACTIF' or param.statut eq 'ACTIF' or empty edit and empty param.statut ? 'selected' : ''}>Actif</option>
              <option value="INACTIF" ${edit.statut.name() eq 'INACTIF' or param.statut eq 'INACTIF' ? 'selected' : ''}>Inactif</option>
            </select>
          </div>
          <div class="field field-full ${not empty errors.mot_de_passe ? 'has-error' : ''}">
            <label for="u-mdp">Mot de passe <span data-pwd-hint hidden>(laisser vide pour ne pas changer)</span><span data-pwd-req>*</span></label>
            <input id="u-mdp" type="password" name="mot_de_passe" autocomplete="new-password" minlength="8" maxlength="100"
                   placeholder="8 caractères minimum, une majuscule et un chiffre">
            <c:if test="${not empty errors.mot_de_passe}"><span class="field-error"><c:out value="${errors.mot_de_passe}"/></span></c:if>
          </div>
        </div>
      </div>
      <div class="modal-foot">
        <button class="btn btn-ghost" type="button" data-close>Annuler</button>
        <button class="btn btn-primary" type="submit"><span data-submit-label>Créer l'utilisateur</span></button>
      </div>
    </form>
  </div>
</div>

<script src="${ctx}/assets/js/app.js"></script>
</body>
</html>
