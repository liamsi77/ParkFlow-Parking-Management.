<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<!DOCTYPE html>
<html lang="fr">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Erreur · ParkFlow</title>
<link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700;800&display=swap" rel="stylesheet">
<link rel="stylesheet" href="${ctx}/assets/css/style.css">
</head>
<body class="error-body">
<div class="error-card">
  <div class="error-code">
    <c:choose>
      <c:when test="${not empty errorStatus}"><c:out value="${errorStatus}"/></c:when>
      <c:when test="${pageContext.errorData != null}"><c:out value="${pageContext.errorData.statusCode}"/></c:when>
      <c:otherwise>500</c:otherwise>
    </c:choose>
  </div>
  <h1>
    <c:choose>
      <c:when test="${pageContext.errorData.statusCode == 404 || errorStatus == 404}">Page introuvable</c:when>
      <c:when test="${pageContext.errorData.statusCode == 403 || errorStatus == 403}">Accès refusé</c:when>
      <c:when test="${errorStatus == 400}">Requête incorrecte</c:when>
      <c:otherwise>Une erreur est survenue</c:otherwise>
    </c:choose>
  </h1>
  <p class="error-message">
    <c:choose>
      <c:when test="${not empty errorMessage}"><c:out value="${errorMessage}"/></c:when>
      <c:when test="${pageContext.errorData != null && pageContext.errorData.throwable != null}">
        Le serveur n'a pas pu traiter votre demande. Veuillez réessayer dans un instant.
      </c:when>
      <c:otherwise>Le serveur n'a pas pu traiter votre demande. Veuillez réessayer dans un instant.</c:otherwise>
    </c:choose>
  </p>
  <c:if test="${not empty errorCause}">
    <p class="error-cause">Référence technique : <code><c:out value="${errorCause}"/></code></p>
  </c:if>
  <div class="error-actions">
    <a class="btn btn-primary" href="${ctx}/dashboard">Retour au tableau de bord</a>
    <a class="btn btn-ghost" href="javascript:history.back()">Page précédente</a>
  </div>
</div>
</body>
</html>
