<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<%@ taglib uri="/tags/app" prefix="app" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" scope="request"/>
<jsp:include page="/fragments/head.jspf"/>
<jsp:include page="/fragments/sidebar.jspf"/>

<c:set var="libres" value="${dispo[0]}"/>
<c:set var="occupees" value="${dispo[1]}"/>
<c:set var="total" value="${dispo[2]}"/>
<c:set var="indisponibles" value="${total - libres - occupees}"/>
<c:set var="ouvert" value="${parking.statut.name() == 'OUVERT'}"/>

<c:choose>
  <c:when test="${libres == 0}">
    <c:set var="dispoClasse" value="avail-none"/>
    <c:set var="dispoLibelle" value="Complet — aucune place libre"/>
    <c:set var="dispoResume" value="Aucune place disponible"/>
  </c:when>
  <c:when test="${libres le 2}">
    <c:set var="dispoClasse" value="avail-low"/>
    <c:set var="dispoLibelle" value="Plus que ${libres} place(s)"/>
    <c:set var="dispoResume" value="Plus que ${libres} place(s) disponible(s)"/>
  </c:when>
  <c:otherwise>
    <c:set var="dispoClasse" value="avail-ok"/>
    <c:set var="dispoLibelle" value="${libres} place(s) libre(s)"/>
    <c:set var="dispoResume" value="${libres} place(s) disponible(s)"/>
  </c:otherwise>
</c:choose>

<c:choose>
  <c:when test="${not ouvert}">
    <c:set var="heroClasse" value="avail-none"/>
    <c:set var="heroLibelle" value="Parking ${parking.statut.name() eq 'MAINTENANCE' ? 'en maintenance' : 'fermé'}"/>
  </c:when>
  <c:otherwise>
    <c:set var="heroClasse" value="${dispoClasse}"/>
    <c:set var="heroLibelle" value="${dispoLibelle}"/>
  </c:otherwise>
</c:choose>

<div class="content">
<jsp:include page="/fragments/topbar.jspf"/>
<main class="main">

  <div class="page-head">
    <div>
      <a class="btn btn-ghost btn-sm" href="${ctx}/decouvrir">← Retour aux parkings</a>
    </div>
  </div>

  <div class="pd-hero">
    <img src="${ctx}/${photo}"
         alt="Photographie du parking <c:out value="${parking.nom}"/>"
         onerror="this.onerror=null;this.src='${ctx}/${photoSecours}'">
    <div class="pd-hero-overlay">
      <span class="pd-hero-badge ${heroClasse}"><c:out value="${heroLibelle}"/></span>
      <h2><c:out value="${parking.nom}"/></h2>
      <p class="parking-loc">
        <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-place"/></svg>
        <span><c:out value="${parking.adresse}"/>, <c:out value="${parking.ville}"/></span>
      </p>
    </div>
  </div>

  <div class="pd-grid" style="margin-top:22px">

    <div>
      <div class="pd-kpis">
        <div class="pd-kpi">
          <span>Places libres</span>
          <strong class="${libres == 0 ? 'is-full' : 'is-free'}">${libres}</strong>
        </div>
        <div class="pd-kpi">
          <span>Occupées</span>
          <strong>${occupees}</strong>
        </div>
        <div class="pd-kpi">
          <span>Places totales</span>
          <strong>${total}</strong>
        </div>
        <div class="pd-kpi">
          <span>Réservées / hors service</span>
          <strong>${indisponibles}</strong>
        </div>
      </div>

      <c:if test="${not empty parking.description}">
        <div class="card" style="margin-top:22px">
          <div class="card-head"><h3>À propos de ce parking</h3></div>
          <div class="card-body">
            <p style="color:var(--text-soft);line-height:1.7;margin:0">
              <c:out value="${parking.description}"/>
            </p>
          </div>
        </div>
      </c:if>

      <div class="card" style="margin-top:22px">
        <div class="card-head"><h3>Tarifs en vigueur</h3></div>
        <div class="card-body" style="padding-top:0">
          <div class="table-wrap">
            <table class="tarif-table">
              <thead>
                <tr>
                  <th>Tarif</th>
                  <th class="num">Par heure</th>
                  <th class="num">Par jour</th>
                  <th>Validité</th>
                </tr>
              </thead>
              <tbody>
              <c:forEach items="${tarifs}" var="t">
                <tr>
                  <td><strong><c:out value="${t.nomTarif}"/></strong></td>
                  <td class="num price">${empty t.prixHeure ? '—' : app:money(t.prixHeure)}</td>
                  <td class="num price">${empty t.prixJour ? '—' : app:money(t.prixJour)}</td>
                  <td class="muted">
                    <c:choose>
                      <c:when test="${empty t.dateDebut && empty t.dateFin}">Illimitée</c:when>
                      <c:otherwise>
                        <c:if test="${not empty t.dateDebut}">du ${app:d(t.dateDebut)}</c:if>
                        <c:if test="${not empty t.dateFin}">au ${app:d(t.dateFin)}</c:if>
                      </c:otherwise>
                    </c:choose>
                  </td>
                </tr>
              </c:forEach>
              <c:if test="${empty tarifs}">
                <tr><td colspan="4" class="empty-cell">Aucun tarif actif pour ce parking.</td></tr>
              </c:if>
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </div>

    <aside>
      <div class="card card-accent">
        <div class="card-head"><h3>Réserver</h3></div>
        <div class="card-body pd-cta">
          <c:choose>
            <c:when test="${ouvert && libres gt 0}">
              <a class="btn btn-primary btn-lg" href="${ctx}/reservations?action=new">
                Réserver une place
              </a>
              <p class="pd-note">
                Vous choisirez le créneau, le véhicule et la place au moment de la réservation.
                Les ${libres} place(s) affichée(s) sont disponibles en base de données à l'instant de l'affichage.
              </p>
            </c:when>
            <c:when test="${not ouvert}">
              <button class="btn btn-ghost btn-lg" type="button" disabled>Parking ${parking.statut.name() eq 'MAINTENANCE' ? 'en maintenance' : 'fermé'}</button>
              <p class="pd-note">Ce parking n'accepte pas de nouvelle réservation pour le moment.</p>
            </c:when>
            <c:otherwise>
              <button class="btn btn-ghost btn-lg" type="button" disabled>Complet</button>
              <p class="pd-note">
                Toutes les places sont actuellement occupées. Revenez plus tard ou consultez
                les autres parkings.
              </p>
              <a class="btn btn-ghost" href="${ctx}/decouvrir">Voir les autres parkings</a>
            </c:otherwise>
          </c:choose>

          <c:if test="${not empty parking.heureOuverture && not empty parking.heureFermeture}">
            <div class="info-strip">
              <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-info"/></svg>
              <span>Ouvert de <strong>${app:t(parking.heureOuverture)}</strong>
                à <strong>${app:t(parking.heureFermeture)}</strong>.</span>
            </div>
          </c:if>
        </div>
      </div>

      <div class="card" style="margin-top:22px">
        <div class="card-head"><h3>En un coup d'œil</h3></div>
        <div class="card-body">
          <div class="detail-row"><span>Statut</span>
            <strong><span class="${app:badge(parking.statut.name())}">${parking.statut.name() eq 'OUVERT' ? 'Ouvert' : parking.statut.name() eq 'FERME' ? 'Fermé' : 'Maintenance'}</span></strong>
          </div>
          <div class="detail-row"><span>Adresse</span><strong><c:out value="${parking.adresse}"/></strong></div>
          <div class="detail-row"><span>Ville</span><strong><c:out value="${parking.ville}"/></strong></div>
          <div class="detail-row"><span>Disponibilité</span><strong>${app:pct(total == 0 ? 0 : (libres * 100.0) / total)}</strong></div>
          <div class="detail-row"><span>Tarifs actifs</span><strong>${fn:length(tarifs)}</strong></div>
        </div>
      </div>
    </aside>

  </div>

  <p class="pd-credit">
    Disponibilités calculées depuis les places enregistrées en base de données.
  </p>

</main>
</div><!-- /.content -->
</div><!-- /.layout -->

<script src="${ctx}/assets/js/app.js"></script>
</body>
</html>
