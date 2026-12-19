package ma.parking.service;

import ma.parking.dto.VehiculeForm;
import ma.parking.exception.BusinessException;
import ma.parking.model.Vehicule;
import ma.parking.repository.UtilisateurRepository;
import ma.parking.repository.VehiculeRepository;

import java.util.List;
import java.util.Optional;

/** Gestion des véhicules (CRUD). */
public class VehiculeService {

    private final VehiculeRepository repo = new VehiculeRepository();
    private final UtilisateurRepository users = new UtilisateurRepository();

    public List<Vehicule> search(String q, Integer idProprietaire, String type) {
        return repo.search(q, idProprietaire, type);
    }

    public Optional<Vehicule> get(int id) {
        return repo.findById(id);
    }

    public Vehicule require(int id) {
        return repo.findById(id).orElseThrow(() ->
                ma.parking.exception.NotFoundException.of("Véhicule", id));
    }

    public void create(VehiculeForm f) {
        f.check();
        var proprio = users.findById(f.idProprietaire).orElse(null);
        if (proprio == null) {
            f.error("id_utilisateur", "Propriétaire introuvable.");
            f.check();
        }
        if (repo.immatriculationExists(f.immatriculation, null)) {
            f.error("immatriculation", "Cette immatriculation est déjà enregistrée.");
        }
        f.check();

        Vehicule v = new Vehicule(proprio, f.immatriculation.toUpperCase(),
                f.marque, f.modele, f.couleur, Vehicule.TypeVehicule.valueOf(f.typeVehicule));
        repo.save(v);
    }

    public void update(VehiculeForm f) {
        f.check();
        Vehicule v = require(f.id);
        var proprio = users.findById(f.idProprietaire).orElse(null);
        if (proprio == null) {
            f.error("id_utilisateur", "Propriétaire introuvable.");
            f.check();
        }
        if (repo.immatriculationExists(f.immatriculation, f.id)) {
            f.error("immatriculation", "Cette immatriculation est déjà enregistrée.");
        }
        f.check();

        v.setProprietaire(proprio);
        v.setImmatriculation(f.immatriculation.toUpperCase());
        v.setMarque(f.marque);
        v.setModele(f.modele);
        v.setCouleur(f.couleur);
        v.setTypeVehicule(Vehicule.TypeVehicule.valueOf(f.typeVehicule));
        repo.save(v);
    }

    public void delete(int id) {
        Vehicule v = require(id);
        if (repo.hasReferences(id)) {
            throw new BusinessException("Impossible de supprimer " + v.getImmatriculation()
                    + " : ce véhicule est lié à des réservations.");
        }
        repo.delete(v);
    }
}
