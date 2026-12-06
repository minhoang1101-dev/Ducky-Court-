
package com.ducky.booking.listener;

import com.ducky.booking.config.*;
import com.ducky.booking.controller.BaseServlet;
import jakarta.servlet.*;
import java.util.concurrent.*;

public final class AppLifecycleListener implements ServletContextListener {

    private AppContext app;
    private ScheduledExecutorService scheduler;

    @Override
    public void contextInitialized(ServletContextEvent event) {
        ServletContext context = event.getServletContext();

        AppConfig config = new AppConfig();
        app = new AppContext(config);

        context.setAttribute(BaseServlet.APP_ATTRIBUTE, app);
        context.setAttribute("demoEnabled", config.demoEnabled());
        context.setAttribute("assetVersion", Long.toString(System.currentTimeMillis()));

        // Configure session cookies
        SessionCookieConfig cookies = context.getSessionCookieConfig();
        cookies.setHttpOnly(true);
        cookies.setSecure(config.secureCookies());
        cookies.setAttribute("SameSite", "Lax");

        // Check database configuration
        DatabaseConnection database = new DatabaseConnection(config);

        if (!database.configured()) {
            context.log("DATABASE_URL is not configured. Skipping startup data initialization.");
            return;
        }

        // Initialize courts and admin account
        try {
            context.log("Starting court initialization...");
            app.seedCourts();
            context.log("Court initialization completed.");

            context.log("Starting admin initialization...");
            app.bootstrapAdmin();
            context.log("Admin initialization completed.");

        } catch (RuntimeException exception) {

            // Print full exception and stack trace in Render Logs
            context.log(
                "Startup data unavailable; check database configuration and schema.",
                exception
            );
        }

        // Start background cleanup scheduler
        scheduler = Executors.newSingleThreadScheduledExecutor(
            r -> {
                Thread thread = new Thread(r, "ducky-expiration");
                thread.setDaemon(true);
                return thread;
            }
        );

        scheduler.scheduleWithFixedDelay(
            () -> {
                try {
                    app.cleanup();
                } catch (RuntimeException exception) {
                    context.log(
                        "Expiration cleanup unavailable; request-time expiry checks remain active.",
                        exception
                    );
                }
            },
            30,
            30,
            TimeUnit.SECONDS
        );
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {

        if (scheduler != null) {
            scheduler.shutdownNow();
        }

        if (app != null) {
            app.close();
        }

        event.getServletContext().removeAttribute(BaseServlet.APP_ATTRIBUTE);
    }
}
