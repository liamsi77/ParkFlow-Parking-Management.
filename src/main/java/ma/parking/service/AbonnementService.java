package ma.parking.service;

import ma.parking.dto.AbonnementForm;
import ma.parking.exception.BusinessException;
import ma.parking.exception.NotFoundException;
import ma.parking.model.Abonnement;
import ma.parking.model.Parking;
import ma.parking.model.Utilisateur;
import ma.parking.config.JpaUtil;
import ma.parking.repository.AbonnementRepository;
import ma.parking.repository.ParkingRepository;
import ma.parking.repository.UtilisateurRepository;

import java.util.List;
import java.util.Optional;

/** Abonnements : CRUD + contrôle de chevauchement + purge des échus. */
public class AbonnementService {

    private final AbonnementRepository repo = new AbonnementRepository();
    private final UtilisateurRepository users = new UtilisateurRepository();
    private final ParkingRepository parkings = new ParkingRepository();

    public List<Abonnement> search(String q, String statut, String type, Integer idParking,
                                   ma.parking.dto.UserSession viewer) {
        repo.expirerEchus(); // maintenance : passe en EXPIRE les abonnements échus
        Integer viewerId = viewer != null && viewer.isClient() ? viewer.getId() : null;
        return repo.search(q, statut, type, idParking, viewerId);
    }

    public Optional<Abonnement> get(int id) {
        return repo.findById(id);
    }

    public Abonnement require(int id) {
        return repo.findById(id).orElseThrow(() ->
                NotFoundException.of("Abonnement", id));
    }

    public void create(AbonnementForm f) {
        f.check();
        Utilisateur client = users.findById(f.idClient).orElse(null);
        Parking parking = parkings.findById(f.idParking).orElse(null);
        if (client == null) {
            f.error("id_utilisateur", "Client introuvable.");
        }
        if (parking == null) {
            f.error("id_parking", "Parking introuvable.");
        }
        f.check();

        // Règle métier : pas deux abonnements actifs qui se chevauchent
        if (repo.existeChevauchement(f.idClient, f.idParking, f.dateDebut, f.dateFin, null)) {
            f.error("date_debut", "Ce client a déjà un abonnement actif en cours sur ce parking "
                    + "pour cette période.");
        }
        f.check();

        Abonnement a = new Abonnement();
        a.setClient(client);
        a.setParking(parking);
        a.setTypeAbonnement(Abonnement.TypeAbonnement.valueOf(f.typeAbonnement));
        a.setDateDebut(f.dateDebut);
        a.setDateFin(f.dateFin);
        a.setPrix(f.prix);
        a.setStatut(Abonnement.Statut.valueOf(f.statut));
        repo.save(a);
    }

    public void update(AbonnementForm f) {
        f.check();
        Abonnement a = require(f.id);
        Utilisateur client = users.findById(f.idClient).orElse(null);
        Parking parking = parkings.findById(f.idParking).orElse(null);
        if (client == null) {
            f.error("id_utilisateur", "Client introuvable.");
        }
        if (parking == null) {
            f.error("id_parking", "Parking introuvable.");
        }
        f.check();

        if (a.getStatut() == Abonnement.Statut.ACTIF
                && repo.existeChevauchement(f.idClient, f.idParking, f.dateDebut, f.dateFin, f.id)) {
            f.error("date_debut", "Chevauchement avec un autre abonnement actif du client.");
        }
        f.check();

        a.setClient(client);
        a.setParking(parking);
        a.setTypeAbonnement(Abonnement.TypeAbonnement.valueOf(f.typeAbonnement));
        a.setDateDebut(f.dateDebut);
        a.setDateFin(f.dateFin);
        a.setPrix(f.prix);
        a.setStatut(Abonnement.Statut.valueOf(f.statut));
        repo.save(a);
    }

    public void cancel(int id) {
        Abonnement a = require(id);
        if (a.getStatut() != Abonnement.Statut.ACTIF) {
            throw new BusinessException("Seul un abonnement actif peut être annulé.");
        }
        JpaUtil.run(em -> em.find(Abonnement.class, id).setStatut(Abonnement.Statut.ANNULE));
    }

    public void delete(int id) {
        Abonnement a = require(id);
        if (a.getStatut() == Abonnement.Statut.ACTIF) {
            throw new BusinessException("Annulez d'abord cet abonnement actif avant de le supprimer.");
        }
        repo.delete(a);
    }
}
