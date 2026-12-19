package ma.parking.dto;

import jakarta.servlet.http.HttpServletRequest;
import ma.parking.util.Parse;
import ma.parking.util.WebUtil;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

public class TarifForm extends Form {

    private static final Set<String> STATUTS = Set.of("ACTIF", "INACTIF");

    public Integer id;
    public Integer idParking;
    public String nomTarif;
    public BigDecimal prixHeure;
    public BigDecimal prixJour;
    public LocalDate dateDebut;
    public LocalDate dateFin;
    public String statut;

    public static TarifForm from(HttpServletRequest req) {
        TarifForm f = new TarifForm();
        f.id = WebUtil.intOrNull(req.getParameter("id"));
        f.idParking = Parse.intParam(req, "id_parking", "Le parking", f.errors);
        f.nomTarif = Parse.required(req, "nom_tarif", "Le nom du tarif", f.errors, 100);
        f.prixHeure = Parse.decimal(req, "prix_heure", "Le prix de l'heure", f.errors, true);
        if (f.prixHeure != null && f.prixHeure.signum() < 0) {
            f.errors.put("prix_heure", "Le prix ne peut pas être négatif.");
        }
        f.prixJour = Parse.decimal(req, "prix_jour", "Le prix du jour", f.errors, false);
        if (f.prixJour != null && f.prixJour.signum() < 0) {
            f.errors.put("prix_jour", "Le prix ne peut pas être négatif.");
        }
        f.dateDebut = Parse.date(req, "date_debut", "La date de début", f.errors);
        f.dateFin = Parse.date(req, "date_fin", "La date de fin", f.errors);
        if (f.dateDebut != null && f.dateFin != null && f.dateFin.isBefore(f.dateDebut)) {
            f.errors.put("date_fin", "La date de fin doit être postérieure au début.");
        }
        f.statut = Parse.str(req, "statut");
        if (f.statut == null || !STATUTS.contains(f.statut)) {
            f.statut = "ACTIF";
        }
        return f;
    }
}
