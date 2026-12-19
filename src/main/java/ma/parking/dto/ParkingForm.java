package ma.parking.dto;

import jakarta.servlet.http.HttpServletRequest;
import ma.parking.util.Parse;
import ma.parking.util.WebUtil;

import java.util.Set;

public class ParkingForm extends Form {

    private static final Set<String> STATUTS = Set.of("OUVERT", "FERME", "MAINTENANCE");

    public Integer id;
    public String nom;
    public String adresse;
    public String ville;
    public Integer capacite;
    public String description;
    public String heureOuverture;
    public String heureFermeture;
    public String statut;

    public static ParkingForm from(HttpServletRequest req) {
        ParkingForm f = new ParkingForm();
        f.id = WebUtil.intOrNull(req.getParameter("id"));
        f.nom = Parse.required(req, "nom", "Le nom", f.errors, 150);
        f.adresse = Parse.required(req, "adresse", "L'adresse", f.errors, 255);
        f.ville = Parse.required(req, "ville", "La ville", f.errors, 100);
        String cap = Parse.str(req, "capacite");
        try {
            f.capacite = cap == null ? null : Integer.parseInt(cap);
            if (f.capacite != null && f.capacite <= 0) {
                f.errors.put("capacite", "La capacité doit être supérieure à 0.");
            }
        } catch (NumberFormatException e) {
            f.errors.put("capacite", "Capacité invalide.");
        }
        if (f.capacite == null && !f.errors.containsKey("capacite")) {
            f.errors.put("capacite", "La capacité est obligatoire.");
        }
        f.description = Parse.str(req, "description");
        f.heureOuverture = Parse.str(req, "heure_ouverture");
        f.heureFermeture = Parse.str(req, "heure_fermeture");
        if (f.heureOuverture != null && !f.heureOuverture.matches("^\\d{2}:\\d{2}$")) {
            f.errors.put("heure_ouverture", "Format HH:mm attendu.");
        }
        if (f.heureFermeture != null && !f.heureFermeture.matches("^\\d{2}:\\d{2}$")) {
            f.errors.put("heure_fermeture", "Format HH:mm attendu.");
        }
        f.statut = Parse.str(req, "statut");
        if (f.statut == null || !STATUTS.contains(f.statut)) {
            f.statut = "OUVERT";
        }
        return f;
    }
}
