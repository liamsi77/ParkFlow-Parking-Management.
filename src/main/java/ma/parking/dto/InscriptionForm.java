package ma.parking.dto;

import jakarta.servlet.http.HttpServletRequest;
import ma.parking.util.Parse;
import ma.parking.util.PasswordUtil;

/**
 * Formulaire d'inscription publique (création d'un compte CLIENT).
 *
 * <p>Aucun champ de rôle n'est lu ici : le rôle est imposé par
 * {@code AuthService.register}. Un compte ADMIN ou EMPLOYE ne peut donc pas
 * être créé par ce formulaire, même en ajoutant un paramètre « role » à la
 * requête.</p>
 */
public class InscriptionForm extends Form {

    public String nomComplet;
    public String prenom;
    public String nom;
    public String email;
    public String telephone;
    public String motDePasse;
    public String confirmation;

    public static InscriptionForm from(HttpServletRequest req) {
        InscriptionForm f = new InscriptionForm();

        f.nomComplet = Parse.required(req, "nom_complet", "Le nom complet", f.errors, 100);
        if (f.nomComplet != null) {
            f.nomComplet = f.nomComplet.replaceAll("\\s+", " ").trim();
            String[] parts = f.nomComplet.split(" ", 2);
            if (parts.length < 2 || parts[0].isEmpty() || parts[1].isEmpty()) {
                f.error("nom_complet", "Indiquez votre prénom et votre nom (ex. : Imad Benali).");
            } else {
                f.prenom = parts[0];
                f.nom = parts[1];
            }
        }

        f.email = Parse.required(req, "email", "L'email", f.errors, 150);
        if (f.email != null && !f.email.matches("^[\\w.+-]+@[\\w-]+\\.[\\w.-]+$")) {
            f.error("email", "Format d'email invalide.");
        }

        f.telephone = Parse.required(req, "telephone", "Le téléphone", f.errors, 20);
        if (f.telephone != null && !f.telephone.matches("^[0-9+(). -]{6,20}$")) {
            f.error("telephone", "Téléphone invalide (6 à 20 caractères).");
        }

        // Ne pas rogner (trim) les mots de passe : la valeur exacte saisie est
        // hachée et doit correspondre à celle envoyée lors de la connexion.
        String rawPwd = req.getParameter("mot_de_passe");
        f.motDePasse = (rawPwd == null || rawPwd.isEmpty()) ? null : rawPwd;
        String pwdError = PasswordUtil.validatePolicy(f.motDePasse);
        if (pwdError != null) {
            f.error("mot_de_passe", pwdError);
        }

        String rawConfirm = req.getParameter("confirmation");
        f.confirmation = (rawConfirm == null || rawConfirm.isEmpty()) ? null : rawConfirm;
        if (f.confirmation == null) {
            f.error("confirmation", "La confirmation du mot de passe est obligatoire.");
        } else if (f.motDePasse != null && !f.motDePasse.equals(f.confirmation)) {
            f.error("confirmation", "Les deux mots de passe ne correspondent pas.");
        }

        return f;
    }

    // Getters requis par JSP EL (${form.nomComplet}, ${form.email}, ${form.telephone}).
    // Les mots de passe ne sont volontairement pas exposés à la vue.
    public String getNomComplet() {
        return nomComplet;
    }

    public String getPrenom() {
        return prenom;
    }

    public String getNom() {
        return nom;
    }

    public String getEmail() {
        return email;
    }

    public String getTelephone() {
        return telephone;
    }
}
