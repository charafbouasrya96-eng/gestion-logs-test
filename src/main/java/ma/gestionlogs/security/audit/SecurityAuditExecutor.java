
package ma.gestionlogs.security.audit;

import java.util.Collection;
import java.util.Objects;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.RejectedExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class SecurityAuditExecutor {

    private static final Logger LOGGER =
            Logger.getLogger(SecurityAuditExecutor.class.getName());

    private final ThreadPoolExecutor executor =
            new ThreadPoolExecutor(
                    2,
                    2,
                    0L,
                    TimeUnit.MILLISECONDS,
                    new ArrayBlockingQueue<>(500)
            );

    private final AuditEventHandler<? super SecurityAuditEvent> handler;

    public SecurityAuditExecutor(
            AuditEventHandler<? super SecurityAuditEvent> handler) {

        this.handler = Objects.requireNonNull(handler);
    }

    public void submit(SecurityAuditEvent event) {

        try {
            executor.execute(() -> {
                try {
                    handler.handle(event);
                } catch (Exception e) {
                    LOGGER.log(
                            Level.SEVERE,
                            "Erreur d'enregistrement de l'audit",
                            e
                    );
                }
            });

        } catch (RejectedExecutionException e) {
            LOGGER.log(
                    Level.SEVERE,
                    "File d'attente d'audit saturée : événement non enregistré.",
                    e
            );
        }
    }

    public void submitAll(
            Collection<? extends SecurityAuditEvent> events) {

        for (SecurityAuditEvent event : events) {
            submit(event);
        }
    }

    public void shutdown() {

        executor.shutdown();

        try {
            if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }

        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
