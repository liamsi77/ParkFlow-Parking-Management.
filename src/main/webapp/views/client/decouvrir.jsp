<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="/tags/app" prefix="app" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" scope="request"/>
<jsp:include page="/fragments/head.jspf"/>
<jsp:include page="/fragments/sidebar.jspf"/>

<div class="content">
<jsp:include page="/fragments/topbar.jspf"/>
<main class="main">

  <div class="page-head">
    <div>
      <h2>Parkings disponibles</h2>
      <p class="page-sub">Disponibilités réelles, calculées place par place</p>
    </div>
    <div class="page-actions">
      <a class="btn btn-primary" href="${ctx}/reservations?action=new">Réserver une place</a>
    </div>
  </div>

  <form class="toolbar" method="get" action="${ctx}/decouvrir">
    <div class="search-field search-field-lg">
      <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-search"/></svg>
      <input type="search" name="q" value="<c:out value="${q}"/>"
             placeholder="Rechercher par nom, adresse ou ville…" aria-label="Rechercher un parking">
    </div>
    <button class="btn btn-ghost" type="submit">Rechercher</button>
    <c:if test="${not empty q}">
      <a class="btn btn-ghost" href="${ctx}/decouvrir">Réinitialiser</a>
    </c:if>
  </form>

  <c:choose>
    <c:when test="${not empty cartes}">
      <div class="parking-grid">
      <c:forEach items="${cartes}" var="c">
        <c:set var="libres" value="${c.libres}"/>
        <c:set var="total" value="${c.total}"/>
        <c:set var="ouvert" value="${c.parking.statut.name() == 'OUVERT'}"/>

        <%-- Seuil d'alerte : affiché comme tel, jamais comme une valeur inventée. --%>
        <c:choose>
          <c:when test="${libres == 0}">
            <c:set var="dispoClasse" value="avail-none"/>
            <c:set var="dispoLibelle" value="Complet"/>
          </c:when>
          <c:when test="${libres le 2}">
            <c:set var="dispoClasse" value="avail-low"/>
            <c:set var="dispoLibelle" value="Plus que ${libres} place(s)"/>
          </c:when>
          <c:otherwise>
            <c:set var="dispoClasse" value="avail-ok"/>
            <c:set var="dispoLibelle" value="${libres} place(s) libre(s)"/>
          </c:otherwise>
        </c:choose>

        <%-- Tarif le plus bas parmi les tarifs actifs du parking. --%>
        <c:set var="prixH" value="${null}"/>
        <c:set var="prixD" value="${null}"/>
        <c:forEach items="${c.tarifs}" var="t">
          <c:if test="${t.statut.name() == 'ACTIF'}">
            <c:if test="${empty prixH or (not empty t.prixHeure and t.prixHeure lt prixH)}">
              <c:set var="prixH" value="${t.prixHeure}"/>
            </c:if>
            <c:if test="${empty prixD or (not empty t.prixJour and t.prixJour lt prixD)}">
              <c:set var="prixD" value="${t.prixJour}"/>
            </c:if>
          </c:if>
        </c:forEach>

        <article class="parking-card">
          <a class="parking-photo" href="${ctx}/decouvrir?id=${c.parking.id}"
             aria-label="Voir le parking <c:out value="${c.parking.nom}"/>">
            <img src="${ctx}/${c.photo}"
                 alt="Photographie du parking <c:out value="${c.parking.nom}"/>"
                 loading="lazy"
                 onerror="this.onerror=null;this.src='${ctx}/${photoSecours}'">
            <span class="avail-pill ${dispoClasse}"><span class="dot"></span><c:out value="${dispoLibelle}"/></span>
          </a>

          <div class="parking-body">
            <h3 class="parking-name"><c:out value="${c.parking.nom}"/></h3>
            <p class="parking-loc">
              <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-place"/></svg>
              <span><c:out value="${c.parking.adresse}"/>, <c:out value="${c.parking.ville}"/></span>
            </p>

            <div class="parking-stats">
              <div class="parking-stat">
                <span>Libres</span>
                <strong class="${libres == 0 ? 'is-full' : 'is-free'}">${libres}</strong>
              </div>
              <div class="parking-stat">
                <span>Occupées</span>
                <strong>${c.occupees}</strong>
              </div>
              <div class="parking-stat">
                <span>Places</span>
                <strong>${total}</strong>
              </div>
            </div>

            <div class="parking-foot">
              <c:choose>
                <c:when test="${not empty prixH}">
                  <span class="price-lg">${app:money(prixH)}<em>de l'heure · ${app:money(prixD)} la journée</em></span>
                </c:when>
                <c:otherwise>
                  <span class="price-lg">—<em>tarif non publié</em></span>
                </c:otherwise>
              </c:choose>
              <a class="btn ${ouvert && libres gt 0 ? 'btn-primary' : 'btn-ghost'} btn-sm"
                 href="${ctx}/decouvrir?id=${c.parking.id}">
                <c:out value="${ouvert ? 'Voir et réserver' : 'Indisponible'}"/>
              </a>
            </div>
          </div>
        </article>
      </c:forEach>
      </div>
    </c:when>

    <c:otherwise>
      <div class="card">
        <div class="card-body empty">
          <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-search"/></svg>
          <c:choose>
            <c:when test="${not empty q}">
              <strong>Aucun parking ne correspond à «&nbsp;<c:out value="${q}"/>&nbsp;»</strong>
              <span>Essayez un autre nom, une autre adresse ou une autre ville.</span>
              <a class="btn btn-ghost btn-sm" href="${ctx}/decouvrir">Voir tous les parkings</a>
            </c:when>
            <c:otherwise>
              <strong>Aucun parking enregistré</strong>
              <span>Les parkings apparaîtront ici dès leur création.</span>
            </c:otherwise>
          </c:choose>
        </div>
      </div>
    </c:otherwise>
  </c:choose>

  <p class="pd-credit">
    Les disponibilités affichées proviennent de la base de données, place par place.
  </p>

</main>
</div><!-- /.content -->
</div><!-- /.layout -->

<script src="${ctx}/assets/js/app.js"></script>
</body>
</html>
