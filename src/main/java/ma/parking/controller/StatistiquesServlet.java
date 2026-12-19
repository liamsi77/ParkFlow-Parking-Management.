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

/** Page statistiques détaillée (également exposée en JSON via /api/stats). */
@WebServlet(name = "StatistiquesServlet", urlPatterns = {"/statistiques", "/api/stats"})
public class StatistiquesServlet extends HttpServlet {

    private final StatsService stats = new StatsService();
    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        UserSession user = WebUtil.user(req);
        Map<String, Object> data = stats.dashboard(user);

        if (req.getServletPath().startsWith("/api/")) {
            resp.setStatus(200);
            resp.setContentType("application/json;charset=UTF-8");
            resp.setHeader("Cache-Control", "no-store");
            resp.getWriter().write(gson.toJson(data));
            return;
        }

        req.setAttribute("activePage", "statistiques");
        req.setAttribute("pageTitle", "Statistiques");
        req.setAttribute("stats", data);
        req.setAttribute("statsJson", gson.toJson(data));
        WebUtil.forward("statistiques", req, resp);
    }
}
