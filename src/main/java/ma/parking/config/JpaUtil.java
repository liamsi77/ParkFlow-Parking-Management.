package ma.parking.config;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import jakarta.persistence.PersistenceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Point d'accès unique au factory {@link EntityManagerFactory}.
 * Toutes les transactions de l'application passent par {@link #tx(Function)} :
 * une seule unité de travail par opération, rollback garanti en cas d'erreur.
 */
public final class JpaUtil {

    private static final Logger LOG = LoggerFactory.getLogger(JpaUtil.class);
    private static EntityManagerFactory emf;

    private JpaUtil() {
    }

    public static synchronized void init() {
        if (emf == null || !emf.isOpen()) {
            LOG.info("Création du factory EntityManager (unité : parkingPU)...");
            emf = Persistence.createEntityManagerFactory("parkingPU");
            LOG.info("Factory EntityManager prêt.");
        }
    }

    public static synchronized void shutdown() {
        if (emf != null && emf.isOpen()) {
            emf.close();
            LOG.info("Factory EntityManager fermé.");
        }
        emf = null;
    }

    public static EntityManager newEntityManager() {
        if (emf == null || !emf.isOpen()) {
            throw new IllegalStateException("Le factory EntityManager n'est pas initialisé.");
        }
        return emf.createEntityManager();
    }

    /** Exécute un travail en transaction (écriture OU lecture) et renvoie le résultat. */
    public static <T> T tx(Function<EntityManager, T> work) {
        EntityManager em = newEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            T result = work.apply(em);
            tx.commit();
            return result;
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                try {
                    tx.rollback();
                } catch (RuntimeException rollbackError) {
                    LOG.error("Échec du rollback", rollbackError);
                }
            }
            throw translate(e);
        } finally {
            em.close();
        }
    }

    /** Version sans résultat (nom distinct pour éviter toute ambiguïté de surcharge). */
    public static void run(Consumer<EntityManager> work) {
        tx(em -> {
            work.accept(em);
            return null;
        });
    }

    /** Traduit les erreurs techniques en exceptions applicatives sûres. */
    private static RuntimeException translate(RuntimeException e) {
        if (e instanceof ma.parking.exception.AppException) {
            return e; // déjà sûre (métier / validation / introuvable)
        }
        if (e instanceof PersistenceException) {
            LOG.error("Erreur de persistance", e);
            return new ma.parking.exception.AppException(
                    "Erreur d'accès à la base de données. Veuillez réessayer.", e);
        }
        return e;
    }
}
