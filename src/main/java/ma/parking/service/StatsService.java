package ma.parking.service;

import ma.parking.dto.UserSession;
import ma.parking.model.Abonnement;
import ma.parking.repository.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Statistiques du tableau de bord : KPI + séries prêtes pour Chart.js.
 * Retourne une Map&lt;String,Object&gt; sérialisable en JSON (Gson).
 */
public class StatsService {

    private static final DateTimeFormatter MOIS = DateTimeFormatter.ofPattern("MMM yy", Locale.FRANCE);

    private final StatsRepository stats = new StatsRepository();
    private final UtilisateurRepository users = new UtilisateurRepository();
    private final ParkingRepository parkings = new ParkingRepository();
    private final PlaceRepository places = new PlaceRepository();
    private final VehiculeRepository vehicules = new VehiculeRepository();
    private final ReservationRepository reservations = new ReservationRepository();
    private final AbonnementRepository abonnements = new AbonnementRepository();
    private final PaiementRepository paiements = new PaiementRepository();

    /** Tableau de bord complet (ADMIN / EMPLOYE) ou simplifié (CLIENT). */
    public Map<String, Object> dashboard(UserSession u) {
        return u != null && u.isClient() ? clientDashboard(u) : staffDashboard();
    }

    private Map<String, Object> staffDashboard() {
        Map<String, Object> m = new LinkedHashMap<>();

        long placesTotal = stats.placesTotal();
        long placesOccupees = stats.placesOccupees();

        m.put("revenueJour", stats.revenueJour());
        m.put("revenueMois", stats.revenueMois());
        m.put("revenueTotal", stats.revenueTotal());
        m.put("entreesJour", stats.entreesJour());
        m.put("sortiesJour", stats.sortiesJour());
        m.put("placesTotal", placesTotal);
        m.put("placesOccupees", placesOccupees);
        m.put("tauxOccupation", placesTotal == 0 ? 0.0
                : round1(100.0 * placesOccupees / placesTotal));
        m.put("reservationsActives", reservations.countActives());
        m.put("reservationsTotal", reservations.countAll());
        m.put("abonnementsActifs", abonnements.countActifs());
        m.put("utilisateurs", users.countAll());
        m.put("clients", stats.countClients());
        m.put("vehicules", vehicules.countAll());
        m.put("parkings", parkings.countAll());
        m.put("parkingsOuverts", parkings.countOuverts());
        m.put("paiementsTotal", paiements.countAll());

        m.put("revenueJours", serieRevenueJours(7));
        m.put("revenueMensuel", serieRevenueMensuel(12));
        m.put("occupation", serieOccupation());
        m.put("statutsResa", serieStatutsResa());
        m.put("modesPaiement", serieModesPaiement());
        m.put("topParkings", serieTopParkings());
        m.put("abonnementsBientot", abonnements.findActifsExpireBientot(7).size());
        return m;
    }

    /** Tableau de bord du client : ses réservations, ses dépenses, son abonnement. */
    private Map<String, Object> clientDashboard(UserSession u) {
        Map<String, Object> m = new LinkedHashMap<>();
        int uid = u.getId();

        List<ma.parking.model.Reservation> mesResas = reservations.search(null, null, null, uid);
        long actives = mesResas.stream().filter(r ->
                r.getStatut() == ma.parking.model.Reservation.Statut.EN_ATTENTE
                        || r.getStatut() == ma.parking.model.Reservation.Statut.CONFIRMEE
                        || r.getStatut() == ma.parking.model.Reservation.Statut.EN_COURS).count();

        BigDecimal du = stats.paiementsJours(3650, uid).stream()
                .map(row -> new BigDecimal(row[1] == null ? "0" : row[1].toString()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Optional<Abonnement> abo = abonnements.search(null, "ACTIF", null, null, uid).stream()
                .findFirst();

        m.put("mesReservations", mesResas.size());
        m.put("reservationsActives", actives);
        m.put("totalDepense", du);
        m.put("monAbonnement", abo.isPresent());
        if (abo.isPresent()) {
            m.put("aboType", abo.get().getTypeLibelle());
            m.put("aboParking", abo.get().getParking().getNom());
            m.put("aboFin", abo.get().getDateFin().toString());
            m.put("aboJoursRestants", Math.max(0,
                    java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), abo.get().getDateFin())));
        }
        m.put("mesVehicules", vehicules.findByProprietaire(uid).size());

        m.put("statutsResa", serieStatutsResaClient(uid));
        m.put("revenueMensuel", serieRevenueMensuelClient(uid, 6));
        m.put("reservationsRecentes", List.of()); // rempli par le contrôleur si besoin
        return m;
    }

    // ------------------------------------------------------------------ séries

    private Map<String, Object> serieRevenueJours(int jours) {
        Map<String, BigDecimal> brut = new HashMap<>();
        for (Object[] row : stats.revenueParJour(jours)) {
            brut.put((String) row[0], dec(row[1]));
        }
        List<String> labels = new ArrayList<>();
        List<BigDecimal> values = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (int i = jours - 1; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            labels.add(d.format(DateTimeFormatter.ofPattern("dd/MM")));
            values.add(brut.getOrDefault(d.toString(), BigDecimal.ZERO));
        }
        Map<String, Object> serie = new LinkedHashMap<>();
        serie.put("labels", labels);
        serie.put("values", values);
        return serie;
    }

    private List<Map<String, Object>> serieRevenueMensuel(int mois) {
        Map<String, BigDecimal> brut = new HashMap<>();
        for (Object[] row : stats.revenueMensuel(mois)) {
            brut.put((String) row[0], dec(row[1]));
        }
        List<Map<String, Object>> out = new ArrayList<>();
        LocalDate cursor = LocalDate.now().withDayOfMonth(1);
        for (int i = mois - 1; i >= 0; i--) {
            LocalDate m = cursor.minusMonths(i);
            String key = String.format("%04d-%02d", m.getYear(), m.getMonthValue());
            Map<String, Object> pt = new LinkedHashMap<>();
            pt.put("label", m.format(MOIS));
            pt.put("value", brut.getOrDefault(key, BigDecimal.ZERO));
            out.add(pt);
        }
        return out;
    }

    private List<Map<String, Object>> serieOccupation() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Object[] row : stats.occupationParParking()) {
            Map<String, Object> e = new LinkedHashMap<>();
            e.put("nom", row[1]);
            e.put("occupee", num(row[2]));
            e.put("libre", num(row[3]));
            e.put("reservee", num(row[4]));
            e.put("horsService", num(row[5]));
            e.put("total", num(row[6]));
            out.add(e);
        }
        return out;
    }

    private List<Map<String, Object>> serieStatutsResa() {
        Map<String, Long> brut = new HashMap<>();
        for (Object[] row : stats.reservationsParStatut()) {
            brut.put((String) row[0], num(row[1]));
        }
        List<Map<String, Object>> out = new ArrayList<>();
        for (String statut : List.of("EN_ATTENTE", "CONFIRMEE", "EN_COURS", "TERMINEE", "ANNULEE")) {
            Map<String, Object> e = new LinkedHashMap<>();
            e.put("statut", statut);
            e.put("libelle", libelleStatut(statut));
            e.put("count", brut.getOrDefault(statut, 0L));
            out.add(e);
        }
        return out;
    }

    private List<Map<String, Object>> serieStatutsResaClient(int uid) {
        Map<String, Long> counts = new HashMap<>();
        for (ma.parking.model.Reservation r : reservations.search(null, null, null, uid)) {
            counts.merge(r.getStatut().name(), 1L, Long::sum);
        }
        List<Map<String, Object>> out = new ArrayList<>();
        for (String statut : List.of("EN_ATTENTE", "CONFIRMEE", "EN_COURS", "TERMINEE", "ANNULEE")) {
            Map<String, Object> e = new LinkedHashMap<>();
            e.put("statut", statut);
            e.put("libelle", libelleStatut(statut));
            e.put("count", counts.getOrDefault(statut, 0L));
            out.add(e);
        }
        return out;
    }

    private List<Map<String, Object>> serieRevenueMensuelClient(int uid, int mois) {
        Map<String, BigDecimal> brut = new HashMap<>();
        for (Object[] row : stats.paiementsJours(31 * mois, uid)) {
            String jour = (String) row[0];
            String cle = jour.substring(0, 7);
            brut.merge(cle, dec(row[1]), BigDecimal::add);
        }
        List<Map<String, Object>> out = new ArrayList<>();
        LocalDate cursor = LocalDate.now().withDayOfMonth(1);
        for (int i = mois - 1; i >= 0; i--) {
            LocalDate m = cursor.minusMonths(i);
            String key = String.format("%04d-%02d", m.getYear(), m.getMonthValue());
            Map<String, Object> pt = new LinkedHashMap<>();
            pt.put("label", m.format(MOIS));
            pt.put("value", brut.getOrDefault(key, BigDecimal.ZERO));
            out.add(pt);
        }
        return out;
    }

    private List<Map<String, Object>> serieModesPaiement() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Object[] row : stats.paiementsParMode()) {
            Map<String, Object> e = new LinkedHashMap<>();
            String mode = (String) row[0];
            e.put("mode", mode);
            e.put("libelle", switch (mode) {
                case "ESPECES" -> "Espèces";
                case "CARTE_BANCAIRE" -> "Carte bancaire";
                default -> "En ligne";
            });
            e.put("count", num(row[1]));
            e.put("montant", dec(row[2]));
            out.add(e);
        }
        return out;
    }

    private List<Map<String, Object>> serieTopParkings() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Object[] row : stats.topParkings(5)) {
            Map<String, Object> e = new LinkedHashMap<>();
            e.put("nom", row[0]);
            e.put("value", dec(row[1]));
            out.add(e);
        }
        return out;
    }

    // ------------------------------------------------------------------ outils

    public static String libelleStatut(String statut) {
        return switch (statut) {
            case "EN_ATTENTE" -> "En attente";
            case "CONFIRMEE" -> "Confirmée";
            case "EN_COURS" -> "En cours";
            case "TERMINEE" -> "Terminée";
            case "ANNULEE" -> "Annulée";
            default -> statut;
        };
    }

    private static BigDecimal dec(Object o) {
        if (o == null) {
            return BigDecimal.ZERO;
        }
        if (o instanceof BigDecimal bd) {
            return bd;
        }
        try {
            return new BigDecimal(o.toString());
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    private static long num(Object o) {
        if (o == null) {
            return 0L;
        }
        if (o instanceof Number n) {
            return n.longValue();
        }
        try {
            return new BigDecimal(o.toString()).longValue();
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    private static double round1(double v) {
        return BigDecimal.valueOf(v).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }
}
