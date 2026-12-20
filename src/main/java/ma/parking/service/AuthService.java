package ma.parking.service;

import ma.parking.dto.InscriptionForm;
import ma.parking.dto.UserSession;
import ma.parking.exception.AppException;
import ma.parking.exception.BusinessException;
import ma.parking.model.Utilisateur;
import ma.parking.repository.UtilisateurRepository;
import ma.parking.util.PasswordUtil;

import java.util.Locale;
import java.util.Optional;

/**
 * Authentification : vérification des identifiants, création de la session
 * et inscription publique d'un compte client.
 */
public class AuthService {

    private final UtilisateurRepository users = new UtilisateurRepository();

    public UserSession login(String email, String motDePasse) {
        if (email == null || email.isBlank() || motDePasse == null || motDePasse.isBlank()) {
            throw new BusinessException("Email et mot de passe sont obligatoires.");
        }
        Optional<Utilisateur> opt = users.findByEmail(email.trim());
        if (opt.isEmpty() || !PasswordUtil.matches(motDePasse, opt.get().getMotDePasse())) {
            throw new BusinessException("Identifiants incorrects.");
        }
        Utilisateur u = opt.get();
        if (!u.isActif()) {
            throw new BusinessException("Votre compte est désactivé. Contactez l'administrateur.");
        }
        return new UserSession(u.getId(), u.getNom(), u.getPrenom(), u.getEmail(), u.getRole());
    }

    /**
     * Inscription publique : crée un compte <b>CLIENT</b> actif.
     *
     * <p>Le rôle est écrit en dur ici et aucun paramètre de rôle n'est lu :
     * les comptes ADMIN et EMPLOYE restent donc réservés à la création
     * depuis l'espace d'administration.</p>
     */
    public void register(InscriptionForm f) {
        f.check(); // erreurs de format déjà collectées par le parse
        String normalizedEmail = f.email.trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(normalizedEmail, null)) {
            f.error("email", "Cette adresse email est déjà utilisée.");
        }
        f.check();

        // Utilisateur(nom, prenom, ...) : le split « prénom nom » est fait
        // par le formulaire. dateCreation et statut ACTIF sont posés par
        // l'entité elle-même.
        Utilisateur u = new Utilisateur(f.nom, f.prenom, normalizedEmail, f.telephone,
                PasswordUtil.hash(f.motDePasse), Utilisateur.Role.CLIENT);
        try {
            users.save(u);
        } catch (AppException e) {
            // Course critique entre deux inscriptions simultanées avec le même email
            if (users.existsByEmail(normalizedEmail, null)) {
                f.error("email", "Cette adresse email est déjà utilisée.");
                f.check();
            }
            throw e;
        }
    }
}
