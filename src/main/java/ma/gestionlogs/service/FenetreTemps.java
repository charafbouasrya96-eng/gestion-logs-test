package ma.gestionlogs.service;

import java.time.Duration;
import java.time.Instant;


public final class FenetreTemps {

    private final Instant debut;
    private final Instant fin;

    /**
     * @throws IllegalArgumentException si un instant est absent ou si debut n'est pas avant fin
     */
    public FenetreTemps(Instant debut, Instant fin) {
        if (debut == null || fin == null || !debut.isBefore(fin)) {
            throw new IllegalArgumentException(
                    "FenetreTemps : il faut debut < fin (recu : " + debut + " et " + fin + ")");
        }
        this.debut = debut;
        this.fin = fin;
    }


    public static FenetreTemps cible(Instant maintenant, Duration duree) {
        if (maintenant == null) {
            throw new IllegalArgumentException("cible : maintenant est null");
        }
        if (duree == null || duree.toMillis() <= 0) {
            throw new IllegalArgumentException("cible : la duree doit etre >= 1 ms");
        }
        long dureeMs = duree.toMillis();
        long maintenantMs = maintenant.toEpochMilli();
        long finMs = maintenantMs - Math.floorMod(maintenantMs, dureeMs);
        Instant fin = Instant.ofEpochMilli(finMs);
        return new FenetreTemps(fin.minus(duree), fin);
    }

    /** La fenetre de meme duree juste avant celle-ci. */
    public FenetreTemps precedente() {
        return new FenetreTemps(debut.minus(duree()), debut);
    }

    /** Vrai si l'instant est dans la fenetre : debut inclus, fin exclue. */
    public boolean contient(Instant instant) {
        return instant != null && !instant.isBefore(debut) && instant.isBefore(fin);
    }

    public Duration duree() {
        return Duration.between(debut, fin);
    }

    public Instant getDebut() {
        return debut;
    }

    public Instant getFin() {
        return fin;
    }

    @Override
    public String toString() {
        return "[" + debut + " ; " + fin + "[";
    }
}