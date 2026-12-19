package ma.parking.model;

import jakarta.persistence.*;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Paiement lié à une réservation. */
@Entity
@Table(name = "paiement")
public class Paiement implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum ModePaiement { ESPECES, CARTE_BANCAIRE, EN_LIGNE }

    public enum Statut { EN_ATTENTE, VALIDE, REFUSE, REMBOURSE }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_paiement")
    private Integer id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_reservation")
    private Reservation reservation;

    @Column(name = "montant", nullable = false, precision = 10, scale = 2)
    private BigDecimal montant;

    @Column(name = "date_paiement")
    private LocalDateTime datePaiement;

    @Enumerated(EnumType.STRING)
    @Column(name = "mode_paiement", nullable = false)
    private ModePaiement modePaiement;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut")
    private Statut statut = Statut.EN_ATTENTE;

    @Column(name = "reference_transaction", unique = true, length = 150)
    private String referenceTransaction;

    public Paiement() {
    }

    public Paiement(Reservation reservation, BigDecimal montant, ModePaiement modePaiement) {
        this.reservation = reservation;
        this.montant = montant;
        this.modePaiement = modePaiement;
        this.datePaiement = LocalDateTime.now();
        this.statut = Statut.VALIDE;
        this.referenceTransaction = "TXN-" + java.util.UUID.randomUUID().toString().substring(0, 12).toUpperCase();
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Reservation getReservation() {
        return reservation;
    }

    public void setReservation(Reservation reservation) {
        this.reservation = reservation;
    }

    public BigDecimal getMontant() {
        return montant;
    }

    public void setMontant(BigDecimal montant) {
        this.montant = montant;
    }

    public LocalDateTime getDatePaiement() {
        return datePaiement;
    }

    public void setDatePaiement(LocalDateTime datePaiement) {
        this.datePaiement = datePaiement;
    }

    public ModePaiement getModePaiement() {
        return modePaiement;
    }

    public void setModePaiement(ModePaiement modePaiement) {
        this.modePaiement = modePaiement;
    }

    public Statut getStatut() {
        return statut;
    }

    public void setStatut(Statut statut) {
        this.statut = statut;
    }

    public String getReferenceTransaction() {
        return referenceTransaction;
    }

    public void setReferenceTransaction(String referenceTransaction) {
        this.referenceTransaction = referenceTransaction;
    }

    public boolean isValide() {
        return statut == Statut.VALIDE;
    }

    public String getModeLibelle() {
        return switch (modePaiement) {
            case ESPECES -> "Espèces";
            case CARTE_BANCAIRE -> "Carte bancaire";
            case EN_LIGNE -> "En ligne";
        };
    }

    @Override
    public String toString() {
        return "Paiement{id=" + id + ", montant=" + montant + ", statut=" + statut + "}";
    }
}
