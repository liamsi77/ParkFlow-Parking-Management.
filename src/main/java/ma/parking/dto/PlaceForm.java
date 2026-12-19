package ma.parking.dto;

import jakarta.servlet.http.HttpServletRequest;
import ma.parking.util.Parse;
import ma.parking.util.WebUtil;

import java.util.Set;

public class PlaceForm extends Form {

    private static final Set<String> TYPES = Set.of("STANDARD", "HANDICAPE", "ELECTRIQUE");
    private static final Set<String> STATUTS = Set.of("LIBRE", "RESERVEE", "OCCUPEE", "HORS_SERVICE");

    public Integer id;
    public String numeroPlace;
    public Integer idParking;
    public String typePlace;
    public String statut;

    public static PlaceForm from(HttpServletRequest req) {
        PlaceForm f = new PlaceForm();
        f.id = WebUtil.intOrNull(req.getParameter("id"));
        f.numeroPlace = Parse.required(req, "numero_place", "Le numéro de place", f.errors, 20);
        if (f.numeroPlace != null && !f.numeroPlace.matches("^[A-Za-z0-9_-]{1,20}$")) {
            f.errors.put("numero_place", "Caractères autorisés : lettres, chiffres, - et _.");
        }
        f.idParking = Parse.intParam(req, "id_parking", "Le parking", f.errors);
        f.typePlace = Parse.str(req, "type_place");
        if (f.typePlace == null || !TYPES.contains(f.typePlace)) {
            f.typePlace = "STANDARD";
        }
        f.statut = Parse.str(req, "statut");
        if (f.statut == null || !STATUTS.contains(f.statut)) {
            f.statut = "LIBRE";
        }
        return f;
    }
}
