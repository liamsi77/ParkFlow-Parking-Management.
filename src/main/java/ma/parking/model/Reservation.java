package ma.parking.model;

import jakarta.persistence.*;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Réservation d'une place : planification, entrée/sortie réelles, calcul du montant. */
@Entity
@Table(name = "reservation")
public class Reservation implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum Statut { EN_ATTENTE, CONFIRMEE, EN_COURS, TERMINEE, ANNULEE }

    public enum StatutPaiement { NON_PAYE, PARTIEL, PAYE, REMBOURSE }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_reservation")
    private Integer id;

    @Column(name = "code_qr", unique = true, length = 255)
    private String codeQr;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_utilisateur")
    private Utilisateur client;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_vehicule")
    private Vehicule vehicule;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_place")
    private Place place;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_tarif")
    private Tarif tarif;

    @Column(name = "date_reservation")
    private LocalDateTime dateReservation;

    @Column(name = "date_debut_prevue", nullable = false)
    private LocalDateTime dateDebutPrevue;

    @Column(name = "date_fin_prevue", nullable = false)
    private LocalDateTime dateFinPrevue;

    @Column(name = "entree_reelle")
    private LocalDateTime entreeReelle;

    @Column(name = "sortie_reelle")
    private LocalDateTime sortieReelle;

    @Column(name = "duree_minutes")
    private Integer dureeMinutes = 0;

    @Column(name = "montant_total", precision = 10, scale = 2)
    private BigDecimal montantTotal = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut")
    private Statut statut = Statut.EN_ATTENTE;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut_paiement")
    private StatutPaiement statutPaiement = StatutPaiement.NON_PAYE;

    public Reservation() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getCodeQr() {
        return codeQr;
    }

    public void setCodeQr(String codeQr) {
        this.codeQr = codeQr;
    }

    public Utilisateur getClient() {
        return client;
    }

    public void setClient(Utilisateur client) {
        this.client = client;
    }

    public Vehicule getVehicule() {
        return vehicule;
    }

    public void setVehicule(Vehicule vehicule) {
        this.vehicule = vehicule;
    }

    public Place getPlace() {
        return place;
    }

    public void setPlace(Place place) {
        this.place = place;
    }

    public Tarif getTarif() {
        return tarif;
    }

    public void setTarif(Tarif tarif) {
        this.tarif = tarif;
    }

    public LocalDateTime getDateReservation() {
        return dateReservation;
    }

    public void setDateReservation(LocalDateTime dateReservation) {
        this.dateReservation = dateReservation;
    }

    public LocalDateTime getDateDebutPrevue() {
        return dateDebutPrevue;
    }

    public void setDateDebutPrevue(LocalDateTime dateDebutPrevue) {
        this.dateDebutPrevue = dateDebutPrevue;
    }

    public LocalDateTime getDateFinPrevue() {
        return dateFinPrevue;
    }

    public void setDateFinPrevue(LocalDateTime dateFinPrevue) {
        this.dateFinPrevue = dateFinPrevue;
    }

    public LocalDateTime getEntreeReelle() {
        return entreeReelle;
    }

    public void setEntreeReelle(LocalDateTime entreeReelle) {
        this.entreeReelle = entreeReelle;
    }

    public LocalDateTime getSortieReelle() {
        return sortieReelle;
    }

    public void setSortieReelle(LocalDateTime sortieReelle) {
        this.sortieReelle = sortieReelle;
    }

    public Integer getDureeMinutes() {
        return dureeMinutes;
    }

    public void setDureeMinutes(Integer dureeMinutes) {
        this.dureeMinutes = dureeMinutes;
    }

    public BigDecimal getMontantTotal() {
        return montantTotal;
    }

    public void setMontantTotal(BigDecimal montantTotal) {
        this.montantTotal = montantTotal;
    }

    public Statut getStatut() {
        return statut;
    }

    public void setStatut(Statut statut) {
        this.statut = statut;
    }

    public StatutPaiement getStatutPaiement() {
        return statutPaiement;
    }

    public void setStatutPaiement(StatutPaiement statutPaiement) {
        this.statutPaiement = statutPaiement;
    }

    public boolean isEntreeEffectuee() {
        return entreeReelle != null;
    }

    public boolean isSortieEffectuee() {
        return sortieReelle != null;
    }

    public boolean isEnCours() {
        return statut == Statut.EN_COURS;
    }

    public boolean isConfirmee() {
        return statut == Statut.CONFIRMEE;
    }

    public boolean isAnnulee() {
        return statut == Statut.ANNULEE;
    }

    public boolean isTerminee() {
        return statut == Statut.TERMINEE;
    }

    public boolean isPaye() {
        return statutPaiement == StatutPaiement.PAYE;
    }

    /** Durée réelle (entrée → sortie) ou en cours d'calcul. */
    public int dureeReelleMinutes() {
        if (entreeReelle == null) {
            return 0;
        }
        java.time.LocalDateTime fin = sortieReelle != null ? sortieReelle : java.time.LocalDateTime.now();
        long minutes = java.time.Duration.between(entreeReelle, fin).toMinutes();
        return (int) Math.max(0, minutes);
    }

    @Override
    public String toString() {
        return "Reservation{id=" + id + ", qr='" + codeQr + "', statut=" + statut + "}";
    }
}
