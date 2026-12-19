package ma.parking.model;

import jakarta.persistence.*;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Tarif horaire/journalier d'un parking, valable sur une période. */
@Entity
@Table(name = "tarif")
public class Tarif implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum Statut { ACTIF, INACTIF }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_tarif")
    private Integer id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_parking")
    private Parking parking;

    @Column(name = "nom_tarif", nullable = false, length = 100)
    private String nomTarif;

    @Column(name = "prix_heure", nullable = false, precision = 10, scale = 2)
    private BigDecimal prixHeure;

    @Column(name = "prix_jour", precision = 10, scale = 2)
    private BigDecimal prixJour;

    @Column(name = "date_debut", nullable = false)
    private LocalDate dateDebut;

    @Column(name = "date_fin")
    private LocalDate dateFin;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut")
    private Statut statut = Statut.ACTIF;

    public Tarif() {
    }

    public Tarif(Parking parking, String nomTarif, BigDecimal prixHeure, BigDecimal prixJour, LocalDate dateDebut) {
        this.parking = parking;
        this.nomTarif = nomTarif;
        this.prixHeure = prixHeure;
        this.prixJour = prixJour;
        this.dateDebut = dateDebut;
        this.statut = Statut.ACTIF;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Parking getParking() {
        return parking;
    }

    public void setParking(Parking parking) {
        this.parking = parking;
    }

    public String getNomTarif() {
        return nomTarif;
    }

    public void setNomTarif(String nomTarif) {
        this.nomTarif = nomTarif;
    }

    public BigDecimal getPrixHeure() {
        return prixHeure;
    }

    public void setPrixHeure(BigDecimal prixHeure) {
        this.prixHeure = prixHeure;
    }

    public BigDecimal getPrixJour() {
        return prixJour;
    }

    public void setPrixJour(BigDecimal prixJour) {
        this.prixJour = prixJour;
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

    public Statut getStatut() {
        return statut;
    }

    public void setStatut(Statut statut) {
        this.statut = statut;
    }

    public boolean isActif() {
        return statut == Statut.ACTIF;
    }

    /** Vérifie que le tarif est en vigueur à la date donnée. */
    public boolean estValable(LocalDate jour) {
        if (statut != Statut.ACTIF) {
            return false;
        }
        if (jour.isBefore(dateDebut)) {
            return false;
        }
        return dateFin == null || !jour.isAfter(dateFin);
    }

    @Override
    public String toString() {
        return "Tarif{id=" + id + ", nom='" + nomTarif + "'}";
    }
}
