package ma.parking.service;

import ma.parking.dto.UtilisateurForm;
import ma.parking.exception.BusinessException;
import ma.parking.model.Utilisateur;
import ma.parking.repository.UtilisateurRepository;
import ma.parking.util.PasswordUtil;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Gestion des comptes (CRUD) — réservé à l'administrateur. */
public class UtilisateurService {

    private final UtilisateurRepository repo = new UtilisateurRepository();

    public List<Utilisateur> search(String q, String role, String statut) {
        return repo.search(q, role, statut);
    }

    public Optional<Utilisateur> get(int id) {
        return repo.findById(id);
    }

    public Utilisateur require(int id) {
        return repo.findById(id).orElseThrow(() ->
                ma.parking.exception.NotFoundException.of("Utilisateur", id));
    }

    public void create(UtilisateurForm f) {
        f.check();
        if (repo.existsByEmail(f.email, null)) {
            f.error("email", "Cet email est déjà utilisé.");
        }
        f.check();

        Utilisateur u = new Utilisateur(f.nom, f.prenom, f.email, f.telephone,
                PasswordUtil.hash(f.motDePasse), Utilisateur.Role.valueOf(f.role));
        u.setStatut(Utilisateur.Statut.valueOf(f.statut));
        u.setDateCreation(LocalDateTime.now());
        repo.save(u);
    }

    public void update(UtilisateurForm f) {
        f.check();
        Utilisateur u = require(f.id);
        if (repo.existsByEmail(f.email, f.id)) {
            f.error("email", "Cet email est déjà utilisé.");
        }
        f.check();

        u.setNom(f.nom);
        u.setPrenom(f.prenom);
        u.setEmail(f.email);
        u.setTelephone(f.telephone);
        u.setRole(Utilisateur.Role.valueOf(f.role));
        u.setStatut(Utilisateur.Statut.valueOf(f.statut));
        if (f.motDePasse != null && !f.motDePasse.isEmpty()) {
            u.setMotDePasse(PasswordUtil.hash(f.motDePasse));
        }
        repo.save(u);
    }

    public void delete(int id, int currentUserId) {
        if (id == currentUserId) {
            throw new BusinessException("Vous ne pouvez pas supprimer votre propre compte.");
        }
        Utilisateur u = require(id);
        if (repo.hasReferences(id)) {
            throw new BusinessException("Impossible de supprimer « " + u.getNomComplet()
                    + " » : ce compte possède des véhicules, réservations ou abonnements. "
                    + "Désactivez-le plutôt (statut INACTIF).");
        }
        repo.delete(u);
    }
}
