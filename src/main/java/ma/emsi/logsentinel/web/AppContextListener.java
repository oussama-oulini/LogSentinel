package ma.emsi.logsentinel.web;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import ma.emsi.logsentinel.exception.ValidationException;
import ma.emsi.logsentinel.persistence.JpaPersistence;
import ma.emsi.logsentinel.service.dto.UserForm;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Starts the application: runs the Flyway migrations, opens the JPA persistence unit, builds the
 * services and, on an empty installation, creates the first administrator from the {@code
 * LOGSENTINEL_ADMIN_*} environment variables. Closes the persistence unit on shutdown.
 */
@WebListener
public class AppContextListener implements ServletContextListener {
    private static final Logger LOG = LoggerFactory.getLogger(AppContextListener.class);

    private JpaPersistence persistence;

    @Override
    public void contextInitialized(ServletContextEvent event) {
        persistence = JpaPersistence.fromEnvironment();
        AppServices services = AppServices.create(persistence);
        event.getServletContext().setAttribute(AppServices.ATTRIBUTE, services);
        bootstrapAdmin(services);
        LOG.info("LogSentinel started");
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        event.getServletContext().removeAttribute(AppServices.ATTRIBUTE);
        if (persistence != null) {
            persistence.close();
        }
    }

    private static void bootstrapAdmin(AppServices services) {
        String password = System.getenv("LOGSENTINEL_ADMIN_PASSWORD");
        if (password == null || password.isBlank()) {
            return;
        }
        UserForm form =
                new UserForm(
                        env("LOGSENTINEL_ADMIN_USERNAME", "admin"),
                        env("LOGSENTINEL_ADMIN_EMAIL", "admin@logsentinel.local"),
                        password,
                        null);
        try {
            services.adminBootstrap()
                    .createFirstAdminIfMissing(form)
                    .ifPresent(
                            admin ->
                                    LOG.info(
                                            "Created first administrator account '{}'",
                                            admin.getUsername()));
        } catch (ValidationException exception) {
            // Never log the password itself.
            LOG.warn("First administrator not created: {}", exception.getMessage());
        }
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}
