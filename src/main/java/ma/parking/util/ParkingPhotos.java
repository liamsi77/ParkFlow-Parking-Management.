package ma.parking.util;

import java.util.Map;

/**
 * Association entre un parking et sa photographie de présentation.
 *
 * <p>La table {@code parking} ne comporte aucune colonne photo et le schéma
 * MySQL est verrouillé (aucun DDL autorisé) : la correspondance est donc
 * portée par l'application et concentrée dans ce seul fichier. Toute place
 * non listée — ou image manquante — obtient le repli générique.</p>
 *
 * <p>Les images vivent dans {@code webapp/assets/img/parkings/} : elles sont
 * servies localement, sans dépendance à un CDN à l'exécution. Les crédits et
 * licences sont détaillés dans {@code CREDITS.md} du même dossier.</p>
 */
public final class ParkingPhotos {

    /** Dossier public, relatif au contexte de l'application. */
    private static final String DOSSIER = "assets/img/parkings/";

    /** Repli professionnel affiché quand aucune photo n'est disponible. */
    private static final String REPLI = "parking-batiment.jpg";

    /** Image de secours servie par l'attribut onerror si un fichier manque. */
    private static final String SECOURS = "placeholder.svg";

    /** id_parking -> fichier photographique. */
    private static final Map<Integer, String> PAR_ID = Map.of(
            1, "parking-a-etages.jpg",
            2, "souterrain.jpg");

    private ParkingPhotos() {
    }

    /** Chemin (relatif au contexte) de la photo d'un parking. */
    public static String pour(Integer idParking) {
        String fichier = idParking == null ? null : PAR_ID.get(idParking);
        return DOSSIER + (fichier == null ? REPLI : fichier);
    }

    /** Repli affiché lorsqu'aucune photo n'est associée au parking. */
    public static String repli() {
        return DOSSIER + REPLI;
    }

    /** Image de secours déclenchée par {@code onerror} si le fichier manque. */
    public static String secours() {
        return DOSSIER + SECOURS;
    }
}
