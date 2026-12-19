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
      <h2>Réservations</h2>
      <p class="page-sub">Réservation de places, confirmation et suivi des séjours</p>
    </div>
    <div class="page-actions">
      <button class="btn btn-primary" type="button" data-open="modal-reservation" data-mode="new">
        <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-plus"/></svg> Nouvelle réservation
      </button>
    </div>
  </div>

  <div class="card">
    <div class="toolbar">
      <form class="filters" method="get" action="${ctx}/reservations">
        <div class="search-field">
          <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-search"/></svg>
          <input type="search" name="q" value="<c:out value='${q}'/>" placeholder="QR, plaque, client, place…">
        </div>
        <select name="statut" class="select">
          <option value="">Tous les statuts</option>
          <option value="EN_ATTENTE" ${filtreStatut eq 'EN_ATTENTE' ? 'selected' : ''}>En attente</option>
          <option value="CONFIRMEE" ${filtreStatut eq 'CONFIRMEE' ? 'selected' : ''}>Confirmée</option>
          <option value="EN_COURS" ${filtreStatut eq 'EN_COURS' ? 'selected' : ''}>En cours</option>
          <option value="TERMINEE" ${filtreStatut eq 'TERMINEE' ? 'selected' : ''}>Terminée</option>
          <option value="ANNULEE" ${filtreStatut eq 'ANNULEE' ? 'selected' : ''}>Annulée</option>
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
        <c:if test="${not empty q or not empty filtreStatut or not empty filtreParking}">
          <a class="btn btn-ghost" href="${ctx}/reservations">Réinitialiser</a>
        </c:if>
      </form>
      <span class="count-pill">${fn:length(reservations)} résultat(s)</span>
    </div>

    <div class="table-wrap">
      <table class="table" id="mainTable">
        <thead>
          <tr>
            <th class="sortable" data-type="text">Réservation</th>
            <th class="sortable" data-type="text">Client</th>
            <th class="sortable" data-type="text">Véhicule</th>
            <th class="sortable" data-type="text">Place</th>
            <th class="sortable" data-type="text">Créneau prévu</th>
            <th class="sortable" data-type="text">Statut</th>
            <th class="sortable" data-type="num">Montant</th>
            <th class="actions-th">Actions</th>
          </tr>
        </thead>
        <tbody>
        <c:forEach var="r" items="${reservations}">
          <tr>
            <td>
              <div class="cell-stack">
                <strong>#${r.id}</strong>
                <em class="mono">${r.codeQr}</em>
              </div>
            </td>
            <td>${r.client.prenom} ${r.client.nom}</td>
            <td><span class="plate plate-sm">${r.vehicule.immatriculation}</span></td>
            <td>
              <div class="cell-stack">
                <strong>${r.place.numeroPlace}</strong>
                <em class="muted">${r.place.parking.nom}</em>
              </div>
            </td>
            <td>
              <div class="cell-stack">
                <span>${app:dt(r.dateDebutPrevue)}</span>
                <em class="muted">→ ${app:dt(r.dateFinPrevue)}</em>
              </div>
            </td>
            <td>
              <span class="${app:badge(r.statut.name())}">${r.statut.name() eq 'EN_ATTENTE' ? 'En attente' : r.statut.name() eq 'CONFIRMEE' ? 'Confirmée' : r.statut.name() eq 'EN_COURS' ? 'En cours' : r.statut.name() eq 'TERMINEE' ? 'Terminée' : 'Annulée'}</span>
              <br><span class="badge ${app:badge(r.statutPaiement.name())}">${r.statutPaiement.name() eq 'PAYE' ? 'Payé' : r.statutPaiement.name() eq 'PARTIEL' ? 'Partiel' : r.statutPaiement.name() eq 'REMBOURSE' ? 'Remboursé' : 'Non payé'}</span>
            </td>
            <td class="num price">${app:money(r.montantTotal)}</td>
            <td class="actions actions-wrap">
              <a class="icon-btn icon-btn-sm" title="Détail / QR"
                 href="${ctx}/reservations?action=detail&id=${r.id}">
                <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-eye"/></svg>
              </a>
              <c:if test="${not r.entreeEffectuee and r.statut.name() ne 'ANNULEE' and r.statut.name() ne 'TERMINEE'}">
                <a class="icon-btn icon-btn-sm" title="Modifier"
                   href="${ctx}/reservations?action=edit&id=${r.id}">
                  <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-edit"/></svg>
                </a>
              </c:if>
              <c:if test="${r.statut.name() eq 'EN_ATTENTE' and sessionScope.user.role ne 'CLIENT'}">
                <form class="inline-form" method="post" action="${ctx}/reservations">
                  <input type="hidden" name="action" value="confirm">
                  <input type="hidden" name="id" value="${r.id}">
                  <button class="icon-btn icon-btn-sm icon-btn-success" title="Confirmer" type="submit">
                    <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-check"/></svg>
                  </button>
                </form>
              </c:if>
              <c:if test="${r.statut.name() eq 'EN_ATTENTE' or r.statut.name() eq 'CONFIRMEE'}">
                <form class="inline-form" method="post" action="${ctx}/reservations"
                      data-confirm="Annuler la réservation #${r.id} ? La place sera libérée.">
                  <input type="hidden" name="action" value="cancel">
                  <input type="hidden" name="id" value="${r.id}">
                  <button class="icon-btn icon-btn-sm icon-btn-warning" title="Annuler" type="submit">
                    <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-x"/></svg>
                  </button>
                </form>
              </c:if>
              <c:if test="${not r.entreeEffectuee}">
                <form class="inline-form" method="post" action="${ctx}/reservations"
                      data-confirm="Supprimer définitivement la réservation #${r.id} ?">
                  <input type="hidden" name="action" value="delete">
                  <input type="hidden" name="id" value="${r.id}">
                  <button class="icon-btn icon-btn-sm icon-btn-danger" title="Supprimer" type="submit">
                    <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-trash"/></svg>
                  </button>
                </form>
              </c:if>
            </td>
          </tr>
        </c:forEach>
        <c:if test="${empty reservations}">
          <tr><td colspan="8" class="empty-cell">
            <div class="empty">
              <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-calendar"/></svg>
              <p>Aucune réservation trouvée.</p>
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

<!-- ============ MODAL RESERVATION ============ -->
<div class="modal-overlay" id="modal-reservation" hidden>
  <div class="modal modal-lg" role="dialog" aria-modal="true" aria-labelledby="modal-reservation-title">
    <div class="modal-head">
      <h3 id="modal-reservation-title"><span data-title-new>Nouvelle réservation</span><span data-title-edit hidden>Modifier la réservation</span></h3>
      <button class="icon-btn" type="button" data-close><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-x"/></svg></button>
    </div>
    <form method="post" action="${ctx}/reservations" novalidate data-cascade="true">
      <input type="hidden" name="action" value="create" data-action-field>
      <input type="hidden" name="id" value="" data-id-field>
      <div class="modal-body">
        <div class="form-grid">
          <c:if test="${sessionScope.user.role ne 'CLIENT'}">
            <div class="field ${not empty errors.id_utilisateur ? 'has-error' : ''}">
              <label for="r-client">Client *</label>
              <select id="r-client" name="id_utilisateur" required>
                <option value="">— Choisir —</option>
                <c:forEach var="cu" items="${clientList}">
                  <option value="${cu.id}"
                          ${edit.client.id eq cu.id or param.id_utilisateur eq cu.id ? 'selected' : ''}>${cu.prenom} ${cu.nom} — ${cu.email}</option>
                </c:forEach>
              </select>
              <c:if test="${not empty errors.id_utilisateur}"><span class="field-error">${errors.id_utilisateur}</span></c:if>
            </div>
          </c:if>
          <c:if test="${sessionScope.user.role eq 'CLIENT'}">
            <input type="hidden" name="id_utilisateur" value="${sessionScope.user.id}">
          </c:if>
          <div class="field ${not empty errors.id_vehicule ? 'has-error' : ''}">
            <label for="r-vehicule">Véhicule *</label>
            <select id="r-vehicule" name="id_vehicule" required data-filter="vehicule">
              <option value="">— Choisir —</option>
            </select>
            <c:if test="${not empty errors.id_vehicule}"><span class="field-error">${errors.id_vehicule}</span></c:if>
          </div>
          <div class="field ${not empty errors.id_parking ? 'has-error' : ''}">
            <label for="r-parking">Parking *</label>
            <select id="r-parking" name="id_parking" required data-source="parking">
              <option value="">— Choisir —</option>
              <c:forEach var="pk" items="${parkingList}">
                <option value="${pk.id}"
                        ${edit.place.parking.id eq pk.id or param.id_parking eq pk.id ? 'selected' : ''}>${pk.nom}</option>
              </c:forEach>
            </select>
            <c:if test="${not empty errors.id_parking}"><span class="field-error">${errors.id_parking}</span></c:if>
          </div>
          <div class="field ${not empty errors.id_place ? 'has-error' : ''}">
            <label for="r-place">Place *</label>
            <select id="r-place" name="id_place" required data-filter="place">
              <option value="">— Choisir un parking d'abord —</option>
            </select>
            <c:if test="${not empty errors.id_place}"><span class="field-error">${errors.id_place}</span></c:if>
          </div>
          <div class="field ${not empty errors.id_tarif ? 'has-error' : ''}">
            <label for="r-tarif">Tarif *</label>
            <select id="r-tarif" name="id_tarif" required data-filter="tarif">
              <option value="">— Choisir un parking d'abord —</option>
            </select>
            <c:if test="${not empty errors.id_tarif}"><span class="field-error">${errors.id_tarif}</span></c:if>
          </div>
          <div class="field ${not empty errors.date_debut ? 'has-error' : ''}">
            <label for="r-dd">Début prévu *</label>
            <input id="r-dd" type="datetime-local" name="date_debut" required
                   value="${not empty edit ? edit.dateDebutPrevue : param.date_debut}">
            <c:if test="${not empty errors.date_debut}"><span class="field-error">${errors.date_debut}</span></c:if>
          </div>
          <div class="field ${not empty errors.date_fin ? 'has-error' : ''}">
            <label for="r-df">Fin prévue *</label>
            <input id="r-df" type="datetime-local" name="date_fin" required
                   value="${not empty edit ? edit.dateFinPrevue : param.date_fin}">
            <c:if test="${not empty errors.date_fin}"><span class="field-error">${errors.date_fin}</span></c:if>
          </div>
        </div>
        <div class="info-strip">
          <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-info"/></svg>
          <span>Le montant est calculé automatiquement à la sortie selon le tarif choisi
            (arrondi à l'heure supérieure, minimum 1 h). Le code QR est généré à la création.</span>
        </div>
      </div>
      <div class="modal-foot">
        <button class="btn btn-ghost" type="button" data-close>Annuler</button>
        <button class="btn btn-primary" type="submit"><span data-submit-label>Enregistrer la réservation</span></button>
      </div>
    </form>
  </div>
</div>

<!-- ============ MODAL DETAIL ============ -->
<c:if test="${not empty reservation}">
<div class="modal-overlay" id="modal-detail" hidden>
  <div class="modal modal-lg" role="dialog" aria-modal="true" aria-labelledby="modal-detail-title">
    <div class="modal-head">
      <h3 id="modal-detail-title">Réservation #${reservation.id}</h3>
      <button class="icon-btn" type="button" data-close><svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-x"/></svg></button>
    </div>
    <div class="modal-body">
      <div class="detail-grid">
        <div class="qr-panel">
          <img src="${ctx}/qr?code=${reservation.codeQr}" alt="QR code ${reservation.codeQr}" width="180" height="180">
          <code>${reservation.codeQr}</code>
          <span class="muted">Scannez à l'entrée du parking</span>
          <a class="btn btn-ghost btn-sm" href="${ctx}/qr?code=${reservation.codeQr}" download="qr-${reservation.id}.png">Télécharger</a>
        </div>
        <div class="detail-list">
          <div class="detail-row"><span>Statut</span><strong><span class="${app:badge(reservation.statut.name())}">${reservation.statut.name() eq 'EN_ATTENTE' ? 'En attente' : reservation.statut.name() eq 'CONFIRMEE' ? 'Confirmée' : reservation.statut.name() eq 'EN_COURS' ? 'En cours' : reservation.statut.name() eq 'TERMINEE' ? 'Terminée' : 'Annulée'}</span></strong></div>
          <div class="detail-row"><span>Paiement</span><strong><span class="${app:badge(reservation.statutPaiement.name())}">${reservation.statutPaiement.name() eq 'PAYE' ? 'Payé' : reservation.statutPaiement.name() eq 'PARTIEL' ? 'Partiel' : reservation.statutPaiement.name() eq 'REMBOURSE' ? 'Remboursé' : 'Non payé'}</span></strong></div>
          <div class="detail-row"><span>Client</span><strong>${reservation.client.prenom} ${reservation.client.nom}</strong></div>
          <div class="detail-row"><span>Véhicule</span><strong>${reservation.vehicule.immatriculation} — ${reservation.vehicule.libelle}</strong></div>
          <div class="detail-row"><span>Place</span><strong>${reservation.place.numeroPlace} · ${reservation.place.parking.nom}</strong></div>
          <div class="detail-row"><span>Tarif</span><strong>${reservation.tarif.nomTarif} — ${app:money(reservation.tarif.prixHeure)}/h</strong></div>
          <div class="detail-row"><span>Créneau prévu</span><strong>${app:dt(reservation.dateDebutPrevue)} → ${app:dt(reservation.dateFinPrevue)}</strong></div>
          <div class="detail-row"><span>Entrée réelle</span><strong>${app:dt(reservation.entreeReelle)}</strong></div>
          <div class="detail-row"><span>Sortie réelle</span><strong>${app:dt(reservation.sortieReelle)}</strong></div>
          <c:if test="${not empty estimation}">
            <div class="detail-row detail-highlight"><span>Estimation</span><strong>${app:money(estimation)}</strong></div>
          </c:if>
          <div class="detail-row"><span>Montant total</span><strong class="price">${app:money(reservation.montantTotal)}</strong></div>
          <div class="detail-row"><span>Déjà payé</span><strong class="price">${app:money(dejaPaye)}</strong></div>
        </div>
      </div>

      <h4 class="section-title">Paiements liés</h4>
      <div class="table-wrap">
        <table class="table table-compact">
          <thead><tr><th>Référence</th><th>Date</th><th>Montant</th><th>Statut</th></tr></thead>
          <tbody>
          <c:forEach var="pm" items="${paiements}">
            <tr>
              <td class="mono">${pm.referenceTransaction}</td>
              <td>${app:dt(pm.datePaiement)}</td>
              <td class="num price">${app:money(pm.montant)}</td>
              <td><span class="${app:badge(pm.statut.name())}">${pm.statut.name() eq 'VALIDE' ? 'Validé' : pm.statut.name() eq 'REFUSE' ? 'Refusé' : pm.statut.name() eq 'REMBOURSE' ? 'Remboursé' : 'En attente'}</span></td>
            </tr>
          </c:forEach>
          <c:if test="${empty paiements}">
            <tr><td colspan="4" class="empty-cell">Aucun paiement enregistré.</td></tr>
          </c:if>
          </tbody>
        </table>
      </div>
    </div>
    <div class="modal-foot">
      <button class="btn btn-ghost" type="button" data-close>Fermer</button>
    </div>
  </div>
</div>
</c:if>

<script>window.FORM_DATA = ${empty formJson ? '{}' : formJson};</script>
<script src="${ctx}/assets/js/app.js"></script>
</body>
</html>
