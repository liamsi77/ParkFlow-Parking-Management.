package ma.parking.controller;

import com.google.gson.Gson;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.parking.dto.UserSession;
import ma.parking.service.StatsService;
import ma.parking.util.WebUtil;

import java.io.IOException;
import java.util.Map;

/**
 * Tableau de bord : une vue réellement distincte par rôle
 * (client / employé / administrateur).
 */
@WebServlet(name = "DashboardServlet", urlPatterns = {"/dashboard"})
public class DashboardServlet extends HttpServlet {

    private final StatsService stats = new StatsService();
    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        UserSession user = WebUtil.user(req);
        Map<String, Object> data = stats.dashboard(user);

        req.setAttribute("activePage", "dashboard");
        req.setAttribute("pageTitle", "Tableau de bord");
        req.setAttribute("stats", data);
        req.setAttribute("statsJson", gson.toJson(data));
        req.setAttribute("isClient", user.isClient());

        // Trois tableaux de bord indépendants : pas de fichier unique qui
        // changerait seulement de texte selon le rôle.
        String vue = user.isAdmin() ? "admin/dashboard"
                : user.isEmploye() ? "employe/dashboard"
                : "client/dashboard";
        WebUtil.forward(vue, req, resp);
    }
}
