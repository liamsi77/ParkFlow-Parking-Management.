package ma.parking.model;

import jakarta.persistence.*;

import java.io.Serializable;
import java.time.LocalDateTime;

/** Compte utilisateur (administrateur, employé ou client). */
@Entity
@Table(name = "utilisateur")
public class Utilisateur implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum Role { ADMIN, EMPLOYE, CLIENT }

    public enum Statut { ACTIF, INACTIF }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_utilisateur")
    private Integer id;

    @Column(name = "nom", nullable = false, length = 100)
    private String nom;

    @Column(name = "prenom", nullable = false, length = 100)
    private String prenom;

    @Column(name = "email", nullable = false, unique = true, length = 150)
    private String email;

    @Column(name = "telephone", length = 20)
    private String telephone;

    @Column(name = "mot_de_passe", nullable = false)
    private String motDePasse;

    @Enumerated(EnumType.STRING)
    @Column(name = "role")
    private Role role = Role.CLIENT;

    @Column(name = "date_creation")
    private LocalDateTime dateCreation;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut")
    private Statut statut = Statut.ACTIF;

    public Utilisateur() {
    }

    public Utilisateur(String nom, String prenom, String email, String telephone,
                       String motDePasse, Role role) {
        this.nom = nom;
        this.prenom = prenom;
        this.email = email;
        this.telephone = telephone;
        this.motDePasse = motDePasse;
        this.role = role;
        this.dateCreation = LocalDateTime.now();
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getTelephone() {
        return telephone;
    }

    public void setTelephone(String telephone) {
        this.telephone = telephone;
    }

    public String getMotDePasse() {
        return motDePasse;
    }

    public void setMotDePasse(String motDePasse) {
        this.motDePasse = motDePasse;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public void setDateCreation(LocalDateTime dateCreation) {
        this.dateCreation = dateCreation;
    }

    public Statut getStatut() {
        return statut;
    }

    public void setStatut(Statut statut) {
        this.statut = statut;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    public boolean isEmploye() {
        return role == Role.EMPLOYE;
    }

    public boolean isClient() {
        return role == Role.CLIENT;
    }

    public boolean isActif() {
        return statut == Statut.ACTIF;
    }

    public String getNomComplet() {
        return prenom + " " + nom;
    }

    /** Libellé français du rôle, utilisé par les vues. */
    public String getRoleLabel() {
        if (role == null) {
            return "—";
        }
        return switch (role) {
            case ADMIN -> "Administrateur";
            case EMPLOYE -> "Employé";
            case CLIENT -> "Client";
        };
    }

    @Override
    public String toString() {
        return "Utilisateur{id=" + id + ", email='" + email + "', role=" + role + "}";
    }
}
