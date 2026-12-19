package ma.parking.dto;

import ma.parking.model.Utilisateur;

import java.io.Serializable;

/** Profil de l'utilisateur connecté, stocké en session. */
public class UserSession implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int id;
    private final String nom;
    private final String prenom;
    private final String email;
    private final Utilisateur.Role role;

    public UserSession(int id, String nom, String prenom, String email, Utilisateur.Role role) {
        this.id = id;
        this.nom = nom;
        this.prenom = prenom;
        this.email = email;
        this.role = role;
    }

    public int getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public String getEmail() {
        return email;
    }

    public Utilisateur.Role getRole() {
        return role;
    }

    public String getFullName() {
        return prenom + " " + nom;
    }

    public String getInitiales() {
        String p = prenom == null || prenom.isEmpty() ? "?" : prenom.substring(0, 1);
        String n = nom == null || nom.isEmpty() ? "" : nom.substring(0, 1);
        return (p + n).toUpperCase();
    }

    public boolean isAdmin() {
        return role == Utilisateur.Role.ADMIN;
    }

    public boolean isEmploye() {
        return role == Utilisateur.Role.EMPLOYE;
    }

    public boolean isClient() {
        return role == Utilisateur.Role.CLIENT;
    }

    public String getRoleLabel() {
        return switch (role) {
            case ADMIN -> "Administrateur";
            case EMPLOYE -> "Employé";
            case CLIENT -> "Client";
        };
    }
}
