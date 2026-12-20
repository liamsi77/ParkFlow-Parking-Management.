package ma.parking.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Hachage des mots de passe (PBKDF2WithHmacSHA256, implémentation JDK native).
 * Format stocké : {@code pbkdf2$<itérations>$<sel base64>$<empreinte base64>}
 *
 * Générer un hash (outil de seed) :
 * {@code java -cp target/classes ma.parking.util.PasswordUtil Admin@123}
 */
public final class PasswordUtil {

    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final String PREFIX = "pbkdf2";
    private static final int ITERATIONS = 120_000;
    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 256;
    private static final int MIN_LENGTH = 8;

    private PasswordUtil() {
    }

    /**
     * Valide la politique de mot de passe :
     * au moins 8 caractères, une majuscule et un chiffre (max 100 caractères).
     * Retourne {@code null} si valide, sinon un message d'erreur en français.
     */
    public static String validatePolicy(String password) {
        if (password == null || password.isEmpty()) {
            return "Le mot de passe est obligatoire.";
        }
        if (password.length() < MIN_LENGTH) {
            return "Le mot de passe doit contenir au moins 8 caractères, une majuscule et un chiffre.";
        }
        if (password.length() > 100) {
            return "Le mot de passe ne doit pas dépasser 100 caractères.";
        }
        boolean hasUpper = false;
        boolean hasDigit = false;
        for (int i = 0; i < password.length(); i++) {
            char c = password.charAt(i);
            if (Character.isUpperCase(c)) {
                hasUpper = true;
            } else if (Character.isDigit(c)) {
                hasDigit = true;
            }
        }
        if (!hasUpper || !hasDigit) {
            return "Le mot de passe doit contenir au moins 8 caractères, une majuscule et un chiffre.";
        }
        return null;
    }

    public static String hash(String rawPassword) {
        if (rawPassword == null || rawPassword.isEmpty()) {
            throw new IllegalArgumentException("Mot de passe vide.");
        }
        byte[] salt = new byte[SALT_BYTES];
        new SecureRandom().nextBytes(salt);
        byte[] key = derive(rawPassword, salt, ITERATIONS);
        Base64.Encoder b64 = Base64.getEncoder();
        return PREFIX + "$" + ITERATIONS + "$" + b64.encodeToString(salt) + "$" + b64.encodeToString(key);
    }

    /** Vérifie un mot de passe clair contre le hash stocké (comparaison constante en temps). */
    public static boolean matches(String rawPassword, String stored) {
        if (rawPassword == null || stored == null || !stored.startsWith(PREFIX + "$")) {
            return false; // ancien format (ex. TEST_HASH_x) ou valeur corrompue
        }
        try {
            String[] parts = stored.split("\\$");
            if (parts.length != 4) {
                return false;
            }
            int iterations = Integer.parseInt(parts[1]);
            byte[] salt = Base64.getDecoder().decode(parts[2]);
            byte[] expected = Base64.getDecoder().decode(parts[3]);
            byte[] actual = derive(rawPassword, salt, iterations);
            return MessageDigest.isEqual(expected, actual);
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static byte[] derive(String password, byte[] salt, int iterations) {
        try {
            javax.crypto.SecretKeyFactory factory = javax.crypto.SecretKeyFactory.getInstance(ALGORITHM);
            javax.crypto.spec.PBEKeySpec spec =
                    new javax.crypto.spec.PBEKeySpec(password.toCharArray(), salt, iterations, KEY_BITS);
            return factory.generateSecret(spec).getEncoded();
        } catch (Exception e) {
            throw new IllegalStateException("Impossible de dériver le hash du mot de passe.", e);
        }
    }

    /** Outil CLI : affiche le hash pour chaque mot de passe passé en argument. */
    public static void main(String[] args) {
        if (args.length == 0) {
            System.err.println("Usage : java -cp target/classes ma.parking.util.PasswordUtil <motDePasse...>");
            return;
        }
        for (String arg : args) {
            System.out.println(hash(arg));
        }
    }
}
