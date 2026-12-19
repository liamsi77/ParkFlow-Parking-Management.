package ma.parking.dto;

import jakarta.servlet.http.HttpServletRequest;
import ma.parking.util.Parse;
import ma.parking.util.WebUtil;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

public class AbonnementForm extends Form {

    private static final Set<String> TYPES = Set.of("HEBDOMADAIRE", "MENSUEL", "ANNUEL");
    private static final Set<String> STATUTS = Set.of("ACTIF", "EXPIRE", "ANNULE");

    public Integer id;
    public Integer idClient;
    public Integer idParking;
    public String typeAbonnement;
    public LocalDate dateDebut;
    public LocalDate dateFin;
    public BigDecimal prix;
    public String statut;

    public static AbonnementForm from(HttpServletRequest req) {
        AbonnementForm f = new AbonnementForm();
        f.id = WebUtil.intOrNull(req.getParameter("id"));
        f.idClient = Parse.intParam(req, "id_utilisateur", "Le client", f.errors);
        f.idParking = Parse.intParam(req, "id_parking", "Le parking", f.errors);
        f.typeAbonnement = Parse.str(req, "type_abonnement");
        if (f.typeAbonnement == null || !TYPES.contains(f.typeAbonnement)) {
            f.errors.put("type_abonnement", "Type d'abonnement obligatoire.");
        }
        f.dateDebut = Parse.date(req, "date_debut", "La date de début", f.errors);
        f.dateFin = Parse.date(req, "date_fin", "La date de fin", f.errors);
        if (f.dateDebut != null && f.dateFin != null) {
            if (f.dateFin.isBefore(f.dateDebut)) {
                f.errors.put("date_fin", "La date de fin doit être postérieure au début.");
            } else if (f.typeAbonnement != null) {
                long jours = java.time.Duration.between(f.dateDebut.atStartOfDay(),
                        f.dateFin.atStartOfDay()).toDays() + 1;
                int max = switch (f.typeAbonnement) {
                    case "HEBDOMADAIRE" -> 7;
                    case "MENSUEL" -> 31;
                    default -> 366;
                };
                if (jours > max) {
                    f.errors.put("date_fin", "Durée maximale pour un abonnement "
                            + f.typeAbonnement.toLowerCase() + " : " + max + " jours.");
                }
            }
        }
        f.prix = Parse.decimal(req, "prix", "Le prix", f.errors, true);
        if (f.prix != null && f.prix.signum() < 0) {
            f.errors.put("prix", "Le prix ne peut pas être négatif.");
        }
        f.statut = Parse.str(req, "statut");
        if (f.statut == null || !STATUTS.contains(f.statut)) {
            f.statut = "ACTIF";
        }
        return f;
    }
}
