package ma.parking.dto;

import jakarta.servlet.http.HttpServletRequest;
import ma.parking.util.Parse;
import ma.parking.util.WebUtil;

import java.math.BigDecimal;
import java.util.Set;

public class PaiementForm extends Form {

    private static final Set<String> MODES = Set.of("ESPECES", "CARTE_BANCAIRE", "EN_LIGNE");

    public Integer idReservation;
    public BigDecimal montant;
    public String modePaiement;

    public static PaiementForm from(HttpServletRequest req) {
        PaiementForm f = new PaiementForm();
        f.idReservation = Parse.intParam(req, "id_reservation", "La réservation", f.errors);
        f.montant = Parse.decimal(req, "montant", "Le montant", f.errors, true);
        if (f.montant != null && f.montant.signum() <= 0) {
            f.errors.put("montant", "Le montant doit être supérieur à 0.");
        }
        f.modePaiement = Parse.str(req, "mode_paiement");
        if (f.modePaiement == null || !MODES.contains(f.modePaiement)) {
            f.errors.put("mode_paiement", "Mode de paiement obligatoire.");
        }
        return f;
    }
}
