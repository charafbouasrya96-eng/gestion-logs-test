package ma.gestionlogs.service;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

public class AnomalyScheduler {

    private final AnomalyDetectionService service;
    private final Duration intervalle;
    private final Supplier<Instant> horloge;

    private final AtomicInteger nbAnalysesReussies = new AtomicInteger();
    private final AtomicInteger nbAnalysesEchouees = new AtomicInteger();

    private ScheduledExecutorService executeur;

    public AnomalyScheduler(AnomalyDetectionService service, Duration intervalle) {
        this(service, intervalle, Instant::now);
    }

    public AnomalyScheduler(AnomalyDetectionService service, Duration intervalle, Supplier<Instant> horloge) {
        if (service == null || horloge == null) {
            throw new IllegalArgumentException("AnomalyScheduler : le service et l'horloge sont obligatoires");
        }
        if (intervalle == null || intervalle.isZero() || intervalle.isNegative()) {
            throw new IllegalArgumentException("AnomalyScheduler : l'intervalle doit etre > 0");
        }
        this.service = service;
        this.intervalle = intervalle;
        this.horloge = horloge;
    }

    public synchronized void demarrer() {
        if (executeur != null) {
            throw new IllegalStateException("Le planificateur est deja demarre");
        }

        executeur = Executors.newSingleThreadScheduledExecutor(tache -> {
            Thread thread = new Thread(tache, "anomaly-scheduler");
            thread.setDaemon(true);
            return thread;
        });
        executeur.scheduleAtFixedRate(this::executerUneAnalyse, 0, intervalle.toMillis(), TimeUnit.MILLISECONDS);
        System.out.println("[PLANIFICATEUR] Demarre : une analyse toutes les " + intervalle.toMillis() + " ms");
    }

    public synchronized void arreter() {
        if (executeur == null) {
            return;
        }
        executeur.shutdown();   
        try {
            if (!executeur.awaitTermination(5, TimeUnit.SECONDS)) {
                executeur.shutdownNow();   
            }
        } catch (InterruptedException e) {
            executeur.shutdownNow();
            Thread.currentThread().interrupt();   
        }
        executeur = null;
        System.out.println("[PLANIFICATEUR] Arrete");
    }

    public synchronized boolean estEnCours() {
        return executeur != null;
    }

    public int getNbAnalysesReussies() {
        return nbAnalysesReussies.get();
    }

    public int getNbAnalysesEchouees() {
        return nbAnalysesEchouees.get();
    }

    private void executerUneAnalyse() {
        try {
            service.analyze(horloge.get());
            nbAnalysesReussies.incrementAndGet();
        } catch (RuntimeException e) {
            nbAnalysesEchouees.incrementAndGet();
            System.err.println("[PLANIFICATEUR] Echec de l'analyse (le planificateur continue) : " + e);
        }
    }
}