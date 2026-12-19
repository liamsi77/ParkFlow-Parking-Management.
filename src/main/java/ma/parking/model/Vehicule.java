package ma.parking.model;

import jakarta.persistence.*;

import java.io.Serializable;

/** Véhicule appartenant à un utilisateur. */
@Entity
@Table(name = "vehicule")
public class Vehicule implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum TypeVehicule { VOITURE, MOTO, CAMION, AUTRE }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_vehicule")
    private Integer id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_utilisateur")
    private Utilisateur proprietaire;

    @Column(name = "immatriculation", nullable = false, unique = true, length = 30)
    private String immatriculation;

    @Column(name = "marque", length = 100)
    private String marque;

    @Column(name = "modele", length = 100)
    private String modele;

    @Column(name = "couleur", length = 50)
    private String couleur;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_vehicule")
    private TypeVehicule typeVehicule = TypeVehicule.VOITURE;

    public Vehicule() {
    }

    public Vehicule(Utilisateur proprietaire, String immatriculation, String marque,
                    String modele, String couleur, TypeVehicule typeVehicule) {
        this.proprietaire = proprietaire;
        this.immatriculation = immatriculation;
        this.marque = marque;
        this.modele = modele;
        this.couleur = couleur;
        this.typeVehicule = typeVehicule;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Utilisateur getProprietaire() {
        return proprietaire;
    }

    public void setProprietaire(Utilisateur proprietaire) {
        this.proprietaire = proprietaire;
    }

    public String getImmatriculation() {
        return immatriculation;
    }

    public void setImmatriculation(String immatriculation) {
        this.immatriculation = immatriculation;
    }

    public String getMarque() {
        return marque;
    }

    public void setMarque(String marque) {
        this.marque = marque;
    }

    public String getModele() {
        return modele;
    }

    public void setModele(String modele) {
        this.modele = modele;
    }

    public String getCouleur() {
        return couleur;
    }

    public void setCouleur(String couleur) {
        this.couleur = couleur;
    }

    public TypeVehicule getTypeVehicule() {
        return typeVehicule;
    }

    public void setTypeVehicule(TypeVehicule typeVehicule) {
        this.typeVehicule = typeVehicule;
    }

    public String getLibelle() {
        StringBuilder sb = new StringBuilder();
        if (marque != null && !marque.isBlank()) {
            sb.append(marque);
        }
        if (modele != null && !modele.isBlank()) {
            if (sb.length() > 0) sb.append(' ');
            sb.append(modele);
        }
        return sb.length() == 0 ? typeVehicule.name() : sb.toString();
    }

    @Override
    public String toString() {
        return "Vehicule{id=" + id + ", immat='" + immatriculation + "'}";
    }
}
