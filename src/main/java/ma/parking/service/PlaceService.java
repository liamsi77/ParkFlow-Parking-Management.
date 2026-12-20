package ma.parking.service;

import ma.parking.dto.PlaceForm;
import ma.parking.exception.BusinessException;
import ma.parking.model.Place;
import ma.parking.repository.ParkingRepository;
import ma.parking.repository.PlaceRepository;

import java.util.List;
import java.util.Optional;

/** Gestion des places (CRUD) avec contrôle de capacité par parking. */
public class PlaceService {

    private final PlaceRepository repo = new PlaceRepository();
    private final ParkingRepository parkings = new ParkingRepository();

    public List<Place> search(String q, Integer idParking, String type, String statut) {
        return repo.search(q, idParking, type, statut);
    }

    public List<Place> findByParking(int idParking) {
        return repo.findByParking(idParking);
    }

    public Optional<Place> get(int id) {
        return repo.findById(id);
    }

    public Place require(int id) {
        return repo.findById(id).orElseThrow(() ->
                ma.parking.exception.NotFoundException.of("Place", id));
    }

    public void create(PlaceForm f) {
        f.check();
        var parking = parkings.findById(f.idParking).orElse(null);
        if (parking == null) {
            f.error("id_parking", "Parking introuvable.");
            f.check();
        }
        if (repo.numeroExists(f.idParking, f.numeroPlace, null)) {
            f.error("numero_place", "Ce numéro existe déjà dans ce parking.");
        }
        // Règle : on ne peut pas dépasser la capacité déclarée du parking
        long existantes = repo.countByParking(f.idParking);
        if (existantes >= parking.getCapacite()) {
            f.error("numero_place", "Capacité maximale atteinte pour « " + parking.getNom()
                    + " » (" + parking.getCapacite() + " places).");
        }
        f.check();

        Place pl = new Place(f.numeroPlace, parking, Place.TypePlace.valueOf(f.typePlace));
        pl.setStatut(Place.Statut.valueOf(f.statut));
        repo.save(pl);
    }

    public void update(PlaceForm f) {
        f.check();
        Place pl = require(f.id);
        var parking = parkings.findById(f.idParking).orElse(null);
        if (parking == null) {
            f.error("id_parking", "Parking introuvable.");
            f.check();
        }
        if (repo.numeroExists(f.idParking, f.numeroPlace, f.id)) {
            f.error("numero_place", "Ce numéro existe déjà dans ce parking.");
        }
        f.check();

        // Une place occupée ne change pas de parking ni ne redevient libre arbitrairement.
        // Comparaison par equals() : l'autoboxing ne met en cache que les Integer
        // de -128 à 127, au-delà « != » comparerait des références et refuserait
        // à tort toute modification d'une place occupée.
        if (pl.isOccupee() && (!pl.getParking().getId().equals(parking.getId())
                || Place.Statut.valueOf(f.statut) != Place.Statut.OCCUPEE)) {
            throw new BusinessException("Impossible de modifier une place occupée "
                    + "tant que le véhicule n'est pas sorti.");
        }

        pl.setNumeroPlace(f.numeroPlace);
        pl.setParking(parking);
        pl.setTypePlace(Place.TypePlace.valueOf(f.typePlace));
        pl.setStatut(Place.Statut.valueOf(f.statut));
        repo.save(pl);
    }

    public void delete(int id) {
        Place pl = require(id);
        if (pl.isOccupee()) {
            throw new BusinessException("Impossible de supprimer la place "
                    + pl.getNumeroPlace() + " : un véhicule y est stationné.");
        }
        if (repo.hasReferences(id)) {
            throw new BusinessException("Impossible de supprimer la place " + pl.getNumeroPlace()
                    + " : elle est liée à des réservations.");
        }
        repo.delete(pl);
    }
}
