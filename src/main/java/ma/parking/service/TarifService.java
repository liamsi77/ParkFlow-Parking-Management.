package ma.parking.service;

import ma.parking.dto.TarifForm;
import ma.parking.exception.BusinessException;
import ma.parking.model.Tarif;
import ma.parking.repository.ParkingRepository;
import ma.parking.repository.TarifRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/** Gestion des tarifs (CRUD) avec cohérence des prix et des périodes. */
public class TarifService {

    private final TarifRepository repo = new TarifRepository();
    private final ParkingRepository parkings = new ParkingRepository();

    public List<Tarif> search(String q, Integer idParking, String statut) {
        return repo.search(q, idParking, statut);
    }

    public List<Tarif> findAll() {
        return repo.findAll();
    }

    public Optional<Tarif> get(int id) {
        return repo.findById(id);
    }

    public Tarif require(int id) {
        return repo.findById(id).orElseThrow(() ->
                ma.parking.exception.NotFoundException.of("Tarif", id));
    }

    public void create(TarifForm f) {
        f.check();
        var parking = parkings.findById(f.idParking).orElse(null);
        if (parking == null) {
            f.error("id_parking", "Parking introuvable.");
            f.check();
        }
        coherencePrix(f);
        f.check();

        Tarif t = new Tarif(parking, f.nomTarif, f.prixHeure, f.prixJour, f.dateDebut);
        t.setDateFin(f.dateFin);
        t.setStatut(Tarif.Statut.valueOf(f.statut));
        repo.save(t);
    }

    public void update(TarifForm f) {
        f.check();
        Tarif t = require(f.id);
        var parking = parkings.findById(f.idParking).orElse(null);
        if (parking == null) {
            f.error("id_parking", "Parking introuvable.");
            f.check();
        }
        coherencePrix(f);
        f.check();

        t.setParking(parking);
        t.setNomTarif(f.nomTarif);
        t.setPrixHeure(f.prixHeure);
        t.setPrixJour(f.prixJour);
        t.setDateDebut(f.dateDebut);
        t.setDateFin(f.dateFin);
        t.setStatut(Tarif.Statut.valueOf(f.statut));
        repo.save(t);
    }

    /** Règle métier : le tarif journalier doit au moins couvrir 1 heure de stationnement. */
    private void coherencePrix(TarifForm f) {
        if (f.prixJour != null && f.prixHeure != null
                && f.prixJour.compareTo(BigDecimal.ZERO) > 0
                && f.prixJour.compareTo(f.prixHeure) < 0) {
            f.error("prix_jour", "Le tarif journalier doit être supérieur ou égal au tarif horaire.");
        }
    }

    public void delete(int id) {
        Tarif t = require(id);
        if (repo.hasReferences(id)) {
            throw new BusinessException("Impossible de supprimer le tarif « " + t.getNomTarif()
                    + " » : il est utilisé par des réservations.");
        }
        repo.delete(t);
    }
}
