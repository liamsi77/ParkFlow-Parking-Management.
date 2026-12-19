package ma.parking.model;

import jakarta.persistence.*;

import java.io.Serializable;

/** Place de stationnement appartenant à un parking. */
@Entity
@Table(name = "place",
       uniqueConstraints = @UniqueConstraint(columnNames = {"id_parking", "numero_place"}))
public class Place implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum TypePlace { STANDARD, HANDICAPE, ELECTRIQUE }

    public enum Statut { LIBRE, RESERVEE, OCCUPEE, HORS_SERVICE }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_place")
    private Integer id;

    @Column(name = "numero_place", nullable = false, length = 20)
    private String numeroPlace;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_parking")
    private Parking parking;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_place")
    private TypePlace typePlace = TypePlace.STANDARD;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut")
    private Statut statut = Statut.LIBRE;

    public Place() {
    }

    public Place(String numeroPlace, Parking parking, TypePlace typePlace) {
        this.numeroPlace = numeroPlace;
        this.parking = parking;
        this.typePlace = typePlace;
        this.statut = Statut.LIBRE;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getNumeroPlace() {
        return numeroPlace;
    }

    public void setNumeroPlace(String numeroPlace) {
        this.numeroPlace = numeroPlace;
    }

    public Parking getParking() {
        return parking;
    }

    public void setParking(Parking parking) {
        this.parking = parking;
    }

    public TypePlace getTypePlace() {
        return typePlace;
    }

    public void setTypePlace(TypePlace typePlace) {
        this.typePlace = typePlace;
    }

    public Statut getStatut() {
        return statut;
    }

    public void setStatut(Statut statut) {
        this.statut = statut;
    }

    public boolean isLibre() {
        return statut == Statut.LIBRE;
    }

    public boolean isOccupee() {
        return statut == Statut.OCCUPEE;
    }

    @Override
    public String toString() {
        return "Place{id=" + id + ", numero='" + numeroPlace + "'}";
    }
}
