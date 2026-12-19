<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<!DOCTYPE html>
<html lang="fr">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Connexion · ParkFlow</title>
<link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700;800&display=swap" rel="stylesheet">
<link rel="stylesheet" href="${ctx}/assets/css/style.css">
</head>
<body class="login-body">
<div class="login-shell">

  <section class="login-hero">
    <div class="login-hero-inner">
      <div class="brand brand-lg">
        <span class="brand-logo">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><path d="M6 4h7a4.5 4.5 0 0 1 0 9H6z"/><path d="M6 13v7"/></svg>
        </span>
        <span class="brand-text">ParkFlow<strong>Système de parking</strong></span>
      </div>
      <h1>Gérez votre parking<br>en toute sérénité.</h1>
      <p>Réservations, entrées/sorties, tarification automatique, paiements et statistiques — une plateforme unique pour votre équipe.</p>
      <ul class="login-features">
        <li><span class="tick">✓</span> Calcul automatique durée &amp; tarif</li>
        <li><span class="tick">✓</span> QR code par réservation</li>
        <li><span class="tick">✓</span> Tableau de bord temps réel</li>
        <li><span class="tick">✓</span> Rôles Admin / Employé / Client</li>
      </ul>
    </div>
    <div class="login-hero-glow"></div>
  </section>

  <section class="login-form-side">
    <div class="login-card">
      <h2>Bienvenue 👋</h2>
      <p class="login-sub">Connectez-vous pour continuer</p>

      <c:if test="${not empty error}">
        <div class="alert alert-danger">
          <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-alert"/></svg>
          <span><c:out value="${error}"/></span>
        </div>
      </c:if>

      <form method="post" action="${ctx}/login" autocomplete="off">
        <input type="hidden" name="next" value="<c:out value="${next}"/>">
        <div class="field">
          <label for="email">Adresse email</label>
          <div class="input-icon">
            <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-mail"/></svg>
            <input type="email" id="email" name="email" required maxlength="150"
                   placeholder="vous@exemple.com"
                   value="<c:out value="${not empty email ? email : demoEmail}"/>">
          </div>
        </div>
        <div class="field">
          <label for="mot_de_passe">Mot de passe</label>
          <div class="input-icon">
            <svg class="ic"><use href="${ctx}/assets/img/icons.svg#i-lock"/></svg>
            <input type="password" id="mot_de_passe" name="mot_de_passe" required
                   placeholder="••••••••">
          </div>
        </div>
        <button type="submit" class="btn btn-primary btn-block btn-lg">Se connecter</button>
      </form>

      <div class="demo-box">
        <p class="demo-title">Comptes de démonstration</p>
        <div class="demo-chips">
          <a class="chip" href="${ctx}/login?demo=admin"><strong>Admin</strong> anas@gmail.com</a>
          <a class="chip" href="${ctx}/login?demo=employe"><strong>Employé</strong> ismail@gmail.com</a>
          <a class="chip" href="${ctx}/login?demo=client"><strong>Client</strong> imad@gmail.com</a>
        </div>
        <ul class="demo-pwd">
          <li><code>Admin@123</code> · <code>Employe@123</code> · <code>Client@123</code></li>
        </ul>
      </div>
    </div>
    <p class="login-footer">© 2026 ParkFlow — Projet Java EE · Jakarta EE 10 · MySQL 8</p>
  </section>
</div>
</body>
</html>
