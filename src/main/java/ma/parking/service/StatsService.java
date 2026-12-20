package ma.parking.service;

import ma.parking.dto.UserSession;
import ma.parking.model.Abonnement;
import ma.parking.model.Place;
import ma.parking.model.Reservation;
import ma.parking.model.Utilisateur;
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

    /**
     * Trois tableaux de bord réellement distincts : le CLIENT gère ses
     * réservations, l'EMPLOYÉ suit l'activité opérationnelle du jour,
     * l'ADMIN pilote l'ensemble du système.
     */
    public Map<String, Object> dashboard(UserSession u) {
        if (u == null) {
            return staffDashboard();
        }
        if (u.isClient()) {
            return clientDashboard(u);
        }
        return u.isEmploye() ? employeDashboard() : adminDashboard();
    }

    /** Tableau de bord administrateur : vue d'ensemble du système. */
    private Map<String, Object> adminDashboard() {
        Map<String, Object> m = staffDashboard();
        m.put("profil", "ADMIN");
        m.put("employes", users.countByRole(Utilisateur.Role.EMPLOYE));
        m.put("placesLibres", places.countByStatut(Place.Statut.LIBRE));
        m.put("reservationsAvecSolde", stats.countReservationsAvecSolde());
        m.put("reservationsRecentes", resumeReservations(reservations.findRecentes(6), 6));
        return m;
    }

    /** Tableau de bord employé : arrivées, départs et encaissements du jour. */
    private Map<String, Object> employeDashboard() {
        Map<String, Object> m = new LinkedHashMap<>();
        LocalDate jour = LocalDate.now();

        long placesTotal = stats.placesTotal();
        long placesOccupees = stats.placesOccupees();

        m.put("profil", "EMPLOYE");
        m.put("revenueJour", stats.revenueJour());
        m.put("revenueMois", stats.revenueMois());
        m.put("entreesJour", stats.entreesJour());
        m.put("sortiesJour", stats.sortiesJour());
        m.put("entreesPrevues", reservations.countEntreesPrevue(jour));
        m.put("sortiesPrevues", reservations.countSortiesPrevue(jour));
        m.put("vehiculesPresents", reservations.countStatut(Reservation.Statut.EN_COURS));
        m.put("enAttenteVerification", reservations.countStatut(Reservation.Statut.EN_ATTENTE));
        m.put("reservationsAvecSolde", stats.countReservationsAvecSolde());
        m.put("placesTotal", placesTotal);
        m.put("placesOccupees", placesOccupees);
        m.put("tauxOccupation", placesTotal == 0 ? 0.0
                : round1(100.0 * placesOccupees / placesTotal));
        m.put("reservationsActives", reservations.countActives());
        m.put("statutsResa", serieStatutsResa());
        m.put("revenueJours", serieRevenueJours(7));
        m.put("occupation", serieOccupation());
        // File de travail : réservations à vérifier, triées du plus ancien au plus récent.
        m.put("reservationsEnAttente",
                resumeReservations(reservations.findStatut(Reservation.Statut.EN_ATTENTE, 8), 8));
        return m;
    }

    /**
     * Forme légère d'une réservation pour l'affichage. Jamais l'entité
     * complète : Gson sérialiserait toutes ses relations EAGER.
     */
    private List<Map<String, Object>> resumeReservations(List<Reservation> liste, int limite) {
        List<Map<String, Object>> out = new ArrayList<>();
        List<Reservation> bornée = liste.size() > limite ? liste.subList(0, limite) : liste;
        for (Reservation r : bornée) {
            Map<String, Object> e = new LinkedHashMap<>();
            e.put("id", r.getId());
            e.put("codeQr", r.getCodeQr());
            e.put("statut", r.getStatut().name());
            e.put("libelle", libelleStatut(r.getStatut().name()));
            e.put("debut", r.getDateDebutPrevue() == null ? "" : r.getDateDebutPrevue().toString());
            e.put("fin", r.getDateFinPrevue() == null ? "" : r.getDateFinPrevue().toString());
            e.put("montant", r.getMontantTotal());
            e.put("place", r.getPlace() == null ? "" : r.getPlace().getNumeroPlace());
            e.put("parking", r.getPlace() == null || r.getPlace().getParking() == null
                    ? "" : r.getPlace().getParking().getNom());
            e.put("statutPaiement", r.getStatutPaiement() == null
                    ? "" : r.getStatutPaiement().name());
            out.add(e);
        }
        return out;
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

        long terminees = mesResas.stream().filter(r ->
                r.getStatut() == Reservation.Statut.TERMINEE).count();
        long aVenir = mesResas.stream().filter(r ->
                (r.getStatut() == Reservation.Statut.CONFIRMEE
                        || r.getStatut() == Reservation.Statut.EN_ATTENTE)
                        && r.getDateDebutPrevue() != null
                        && r.getDateDebutPrevue().isAfter(java.time.LocalDateTime.now())).count();

        m.put("mesReservations", mesResas.size());
        m.put("reservationsActives", actives);
        m.put("reservationsTerminees", terminees);
        m.put("reservationsAVenir", aVenir);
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
        // Historique réel du client (le dépôt est déjà trié du plus récent au plus ancien).
        m.put("reservationsRecentes", resumeReservations(mesResas, 5));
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
