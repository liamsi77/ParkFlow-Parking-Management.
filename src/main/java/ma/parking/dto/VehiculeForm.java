package ma.parking.dto;

import jakarta.servlet.http.HttpServletRequest;
import ma.parking.util.Parse;
import ma.parking.util.WebUtil;

import java.util.Set;

public class VehiculeForm extends Form {

    private static final Set<String> TYPES = Set.of("VOITURE", "MOTO", "CAMION", "AUTRE");

    public Integer id;
    public Integer idProprietaire;
    public String immatriculation;
    public String marque;
    public String modele;
    public String couleur;
    public String typeVehicule;

    public static VehiculeForm from(HttpServletRequest req) {
        VehiculeForm f = new VehiculeForm();
        f.id = WebUtil.intOrNull(req.getParameter("id"));
        f.idProprietaire = Parse.intParam(req, "id_utilisateur", "Le propriétaire", f.errors);
        f.immatriculation = Parse.required(req, "immatriculation", "L'immatriculation", f.errors, 30);
        if (f.immatriculation != null && f.immatriculation.length() < 4) {
            f.errors.put("immatriculation", "Immatriculation trop courte.");
        }
        f.marque = Parse.str(req, "marque");
        f.modele = Parse.str(req, "modele");
        f.couleur = Parse.str(req, "couleur");
        f.typeVehicule = Parse.str(req, "type_vehicule");
        if (f.typeVehicule == null || !TYPES.contains(f.typeVehicule)) {
            f.typeVehicule = "VOITURE";
        }
        if (f.marque != null && f.marque.length() > 100) {
            f.errors.put("marque", "100 caractères maximum.");
        }
        if (f.modele != null && f.modele.length() > 100) {
            f.errors.put("modele", "100 caractères maximum.");
        }
        if (f.couleur != null && f.couleur.length() > 50) {
            f.errors.put("couleur", "50 caractères maximum.");
        }
        return f;
    }
}
