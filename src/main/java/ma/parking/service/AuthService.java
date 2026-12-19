package ma.parking.service;

import ma.parking.dto.UserSession;
import ma.parking.exception.BusinessException;
import ma.parking.model.Utilisateur;
import ma.parking.repository.UtilisateurRepository;
import ma.parking.util.PasswordUtil;

import java.util.Optional;

/** Authentification : vérification des identifiants et construction de la session. */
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
}
