package ma.parking.model;

import jakarta.persistence.*;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Abonnement d'un client à un parking (accès illimité sur la période). */
@Entity
@Table(name = "abonnement")
public class Abonnement implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum TypeAbonnement { HEBDOMADAIRE, MENSUEL, ANNUEL }

    public enum Statut { ACTIF, EXPIRE, ANNULE }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_abonnement")
    private Integer id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_utilisateur")
    private Utilisateur client;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_parking")
    private Parking parking;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_abonnement", nullable = false)
    private TypeAbonnement typeAbonnement;

    @Column(name = "date_debut", nullable = false)
    private LocalDate dateDebut;

    @Column(name = "date_fin", nullable = false)
    private LocalDate dateFin;

    @Column(name = "prix", nullable = false, precision = 10, scale = 2)
    private BigDecimal prix;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut")
    private Statut statut = Statut.ACTIF;

    public Abonnement() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Utilisateur getClient() {
        return client;
    }

    public void setClient(Utilisateur client) {
        this.client = client;
    }

    public Parking getParking() {
        return parking;
    }

    public void setParking(Parking parking) {
        this.parking = parking;
    }

    public TypeAbonnement getTypeAbonnement() {
        return typeAbonnement;
    }

    public void setTypeAbonnement(TypeAbonnement typeAbonnement) {
        this.typeAbonnement = typeAbonnement;
    }

    public LocalDate getDateDebut() {
        return dateDebut;
    }

    public void setDateDebut(LocalDate dateDebut) {
        this.dateDebut = dateDebut;
    }

    public LocalDate getDateFin() {
        return dateFin;
    }

    public void setDateFin(LocalDate dateFin) {
        this.dateFin = dateFin;
    }

    public BigDecimal getPrix() {
        return prix;
    }

    public void setPrix(BigDecimal prix) {
        this.prix = prix;
    }

    public Statut getStatut() {
        return statut;
    }

    public void setStatut(Statut statut) {
        this.statut = statut;
    }

    public boolean isActif() {
        return statut == Statut.ACTIF;
    }

    /** Couvre-t-il la date donnée ? */
    public boolean couvre(LocalDate jour) {
        return statut == Statut.ACTIF
                && !jour.isBefore(dateDebut)
                && !jour.isAfter(dateFin);
    }

    public boolean estPerime() {
        return statut == Statut.ACTIF && dateFin.isBefore(LocalDate.now());
    }

    public String getTypeLibelle() {
        return switch (typeAbonnement) {
            case HEBDOMADAIRE -> "Hebdomadaire";
            case MENSUEL -> "Mensuel";
            case ANNUEL -> "Annuel";
        };
    }

    @Override
    public String toString() {
        return "Abonnement{id=" + id + ", type=" + typeAbonnement + ", statut=" + statut + "}";
    }
}
