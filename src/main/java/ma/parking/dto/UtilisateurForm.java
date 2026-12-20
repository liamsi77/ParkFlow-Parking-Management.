package ma.parking.dto;

import jakarta.servlet.http.HttpServletRequest;
import ma.parking.util.Parse;
import ma.parking.util.PasswordUtil;
import ma.parking.util.WebUtil;

import java.util.Set;

public class UtilisateurForm extends Form {

    private static final Set<String> ROLES = Set.of("ADMIN", "EMPLOYE", "CLIENT");
    private static final Set<String> STATUTS = Set.of("ACTIF", "INACTIF");

    public Integer id;
    public String nom;
    public String prenom;
    public String email;
    public String telephone;
    public String motDePasse; // vide = conserver l'actuel en modification
    public String role;
    public String statut;

    public static UtilisateurForm from(HttpServletRequest req) {
        UtilisateurForm f = new UtilisateurForm();
        f.id = WebUtil.intOrNull(req.getParameter("id"));
        f.nom = Parse.required(req, "nom", "Le nom", f.errors, 100);
        f.prenom = Parse.required(req, "prenom", "Le prénom", f.errors, 100);
        f.email = Parse.required(req, "email", "L'email", f.errors, 150);
        if (f.email != null && !f.email.matches("^[\\w.+-]+@[\\w-]+\\.[\\w.-]+$")) {
            f.errors.put("email", "Format d'email invalide.");
        }
        f.telephone = Parse.str(req, "telephone");
        if (f.telephone != null && !f.telephone.matches("^[0-9+(). -]{6,20}$")) {
            f.errors.put("telephone", "Téléphone invalide (6 à 20 caractères).");
        }
        // Ne pas rogner (trim) les mots de passe.
        String rawPwd = req.getParameter("mot_de_passe");
        f.motDePasse = (rawPwd == null || rawPwd.isEmpty()) ? null : rawPwd;
        f.role = Parse.str(req, "role");
        f.statut = Parse.str(req, "statut");

        if (f.role == null || !ROLES.contains(f.role)) {
            f.errors.put("role", "Rôle obligatoire.");
        }
        if (f.statut == null || !STATUTS.contains(f.statut)) {
            f.statut = "ACTIF";
        }
        if (f.id == null) {
            String pwdError = PasswordUtil.validatePolicy(f.motDePasse);
            if (pwdError != null) {
                f.errors.put("mot_de_passe", pwdError);
            }
        } else if (f.motDePasse != null) {
            String pwdError = PasswordUtil.validatePolicy(f.motDePasse);
            if (pwdError != null) {
                f.errors.put("mot_de_passe", pwdError);
            }
        }
        return f;
    }
}
