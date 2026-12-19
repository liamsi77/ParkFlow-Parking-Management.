package ma.parking.service;

import ma.parking.dto.ParkingForm;
import ma.parking.exception.BusinessException;
import ma.parking.model.Parking;
import ma.parking.repository.ParkingRepository;
import ma.parking.repository.PlaceRepository;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/** Gestion des parkings (CRUD). */
public class ParkingService {

    private final ParkingRepository repo = new ParkingRepository();
    private final PlaceRepository places = new PlaceRepository();

    public List<Parking> search(String q, String statut) {
        return repo.search(q, statut);
    }

    public List<Parking> findAll() {
        return repo.findAll();
    }

    public Optional<Parking> get(int id) {
        return repo.findById(id);
    }

    public Parking require(int id) {
        return repo.findById(id).orElseThrow(() ->
                ma.parking.exception.NotFoundException.of("Parking", id));
    }

    public void create(ParkingForm f) {
        f.check();
        Parking p = build(f);
        p.setDateCreation(LocalDateTime.now());
        repo.save(p);
    }

    public void update(ParkingForm f) {
        f.check();
        Parking p = require(f.id);

        // Règle : la capacité ne peut pas descendre sous le nombre de places existantes
        long placesExistantes = places.countByParking(f.id);
        if (f.capacite < placesExistantes) {
            f.error("capacite", "La capacité (" + f.capacite
                    + ") est inférieure au nombre de places existantes (" + placesExistantes + ").");
        }
        f.check();

        p.setNom(f.nom);
        p.setAdresse(f.adresse);
        p.setVille(f.ville);
        p.setCapacite(f.capacite);
        p.setDescription(f.description);
        p.setHeureOuverture(parseHeure(f.heureOuverture));
        p.setHeureFermeture(parseHeure(f.heureFermeture));
        p.setStatut(Parking.Statut.valueOf(f.statut));
        repo.save(p);
    }

    public void delete(int id) {
        Parking p = require(id);
        if (places.countByParking(id) > 0) {
            throw new BusinessException("Impossible de supprimer « " + p.getNom()
                    + " » : ce parking contient encore des places.");
        }
        if (repo.hasReferences(id)) {
            throw new BusinessException("Impossible de supprimer « " + p.getNom()
                    + " » : des tarifs ou abonnements y sont rattachés.");
        }
        repo.delete(p);
    }

    private Parking build(ParkingForm f) {
        Parking p = new Parking(f.nom, f.adresse, f.ville, f.capacite, f.description);
        p.setHeureOuverture(parseHeure(f.heureOuverture));
        p.setHeureFermeture(parseHeure(f.heureFermeture));
        p.setStatut(Parking.Statut.valueOf(f.statut));
        return p;
    }

    private static LocalTime parseHeure(String hhmm) {
        if (hhmm == null || hhmm.isBlank()) {
            return null;
        }
        return LocalTime.parse(hhmm);
    }
}
