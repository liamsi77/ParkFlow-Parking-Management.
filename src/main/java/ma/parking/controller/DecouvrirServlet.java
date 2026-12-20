package ma.parking.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.parking.model.Parking;
import ma.parking.repository.ParkingRepository;
import ma.parking.repository.StatsRepository;
import ma.parking.repository.TarifRepository;
import ma.parking.util.ParkingPhotos;
import ma.parking.util.WebUtil;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Découverte des parkings (espace client) : liste des parkings avec
 * disponibilité réelle et tarifs, puis fiche détaillée.
 *
 * <p>Les disponibilités proviennent exclusivement des lignes de la table
 * {@code place} — jamais du champ {@code capacite}, qui n'est qu'une
 * capacité déclarative. Une seule requête couvre tous les parkings.</p>
 */
@WebServlet(name = "DecouvrirServlet", urlPatterns = {"/decouvrir"})
public class DecouvrirServlet extends HttpServlet {

    private final ParkingRepository parkings = new ParkingRepository();
    private final TarifRepository tarifs = new TarifRepository();
    private final StatsRepository stats = new StatsRepository();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setAttribute("activePage", "decouvrir");
        req.setAttribute("pageTitle", "Parkings");
        req.setAttribute("photoSecours", ParkingPhotos.secours());

        Map<Integer, long[]> dispo = disponibilites();

        String idParam = req.getParameter("id");
        if (idParam != null && !idParam.isBlank()) {
            Parking p = null;
            try {
                p = parkings.findById(Integer.parseInt(idParam.trim())).orElse(null);
            } catch (NumberFormatException e) {
                p = null;
            }
            if (p == null) {
                resp.sendRedirect(req.getContextPath() + "/decouvrir");
                return;
            }
            req.setAttribute("parking", p);
            req.setAttribute("photo", ParkingPhotos.pour(p.getId()));
            req.setAttribute("dispo", dispo.getOrDefault(p.getId(), new long[]{0, 0, 0}));
            req.setAttribute("tarifs", tarifs.findActifsByParking(p.getId()));
            WebUtil.forward("client/parking-detail", req, resp);
            return;
        }

        List<Map<String, Object>> cartes = new ArrayList<>();
        String q = req.getParameter("q");
        for (Parking p : parkings.findAll()) {
            if (q != null && !q.isBlank() && !correspond(p, q.trim())) {
                continue;
            }
            long[] d = dispo.getOrDefault(p.getId(), new long[]{0, 0, 0});
            Map<String, Object> c = new LinkedHashMap<>();
            c.put("parking", p);
            c.put("photo", ParkingPhotos.pour(p.getId()));
            c.put("libres", d[0]);
            c.put("occupees", d[1]);
            c.put("total", d[2]);
            c.put("tarifs", tarifs.findActifsByParking(p.getId()));
            cartes.add(c);
        }
        req.setAttribute("cartes", cartes);
        req.setAttribute("q", q == null ? "" : q);
        WebUtil.forward("client/decouvrir", req, resp);
    }

    /** Recherche insensible à la casse sur le nom, l'adresse ou la ville. */
    private static boolean correspond(Parking p, String q) {
        String needle = q.toLowerCase(Locale.FRANCE);
        return contains(p.getNom(), needle) || contains(p.getAdresse(), needle)
                || contains(p.getVille(), needle);
    }

    private static boolean contains(String valeur, String needle) {
        return valeur != null && valeur.toLowerCase(Locale.FRANCE).contains(needle);
    }

    /**
     * {@code id_parking -> [libres, occupées, total]} en une seule requête.
     * Un parking sans place n'apparaît pas dans le résultat : valeur par
     * défaut à zéro plutôt que disponibilité inventée.
     */
    private Map<Integer, long[]> disponibilites() {
        Map<Integer, long[]> out = new HashMap<>();
        for (Object[] row : stats.occupationParParking()) {
            int id = ((Number) row[0]).intValue();
            long occupees = ((Number) row[2]).longValue();
            long libres = ((Number) row[3]).longValue();
            long total = ((Number) row[6]).longValue();
            out.put(id, new long[]{libres, occupees, total});
        }
        return out;
    }
}
