package ma.parking.dto;

import jakarta.servlet.http.HttpServletRequest;
import ma.parking.util.Parse;
import ma.parking.util.WebUtil;

import java.time.LocalDateTime;

public class ReservationForm extends Form {

    public Integer id;
    public Integer idClient;
    public Integer idVehicule;
    public Integer idParking;
    public Integer idPlace;
    public Integer idTarif;
    public LocalDateTime dateDebut;
    public LocalDateTime dateFin;

    public static ReservationForm from(HttpServletRequest req) {
        ReservationForm f = new ReservationForm();
        f.id = WebUtil.intOrNull(req.getParameter("id"));
        f.idClient = Parse.intParam(req, "id_utilisateur", "Le client", f.errors);
        f.idVehicule = Parse.intParam(req, "id_vehicule", "Le véhicule", f.errors);
        f.idParking = Parse.intParam(req, "id_parking", "Le parking", f.errors);
        f.idPlace = Parse.intParam(req, "id_place", "La place", f.errors);
        f.idTarif = Parse.intParam(req, "id_tarif", "Le tarif", f.errors);
        f.dateDebut = Parse.dateTime(req, "date_debut", "La date de début", f.errors);
        f.dateFin = Parse.dateTime(req, "date_fin", "La date de fin", f.errors);
        if (f.dateDebut != null && f.dateFin != null && !f.dateFin.isAfter(f.dateDebut)) {
            f.errors.put("date_fin", "La date de fin doit être postérieure à la date de début.");
        }
        return f;
    }
}
