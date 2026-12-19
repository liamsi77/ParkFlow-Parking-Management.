package ma.parking.config;

import jakarta.persistence.EntityManager;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Cycle de vie de la couche de persistance :
 * ouverture du factory EntityManager au démarrage du contexte web,
 * fermeture propre à l'arrêt.
 */
public class AppContextListener implements ServletContextListener {

    private static final Logger LOG = LoggerFactory.getLogger(AppContextListener.class);

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        try {
            JpaUtil.init();
            // Test réel de connexion à parking_db
            JpaUtil.tx(em -> em.createNativeQuery("SELECT 1", Integer.class).getSingleResult());
            LOG.info("Connexion MySQL à parking_db vérifiée.");
        } catch (RuntimeException e) {
            LOG.error("Impossible d'initialiser la connexion à parking_db "
                    + "(vérifiez que MySQL tourne sur 127.0.0.1:3306 et que parking_db existe).", e);
            throw e;
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        JpaUtil.shutdown();
    }
}
