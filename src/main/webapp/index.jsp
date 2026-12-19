<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%
    // Point d'entrée : redirection vers le tableau de bord (le filtre redirige vers /login si besoin)
    response.sendRedirect(request.getContextPath() + "/dashboard");
%>
