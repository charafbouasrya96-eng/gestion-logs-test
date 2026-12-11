package ma.gestionlogs.service;


public final class ComptesFenetre {

    private final long nbLogs;
    private final long nbGraves;

    
    public ComptesFenetre(long nbLogs, long nbGraves) {
        if (nbLogs < 0 || nbGraves < 0 || nbGraves > nbLogs) {
            throw new IllegalArgumentException(
                    "ComptesFenetre : il faut 0 <= nbGraves <= nbLogs (recu : "
                            + nbGraves + " graves sur " + nbLogs + " logs)");
        }
        this.nbLogs = nbLogs;
        this.nbGraves = nbGraves;
    }

    public long getNbLogs() {
        return nbLogs;
    }

    public long getNbGraves() {
        return nbGraves;
    }

    /** Vrai si la fenetre ne contient aucun log. */
    public boolean estVide() {
        return nbLogs == 0;
    }

    
    public double proportionGraves() {
        if (estVide()) {
            throw new IllegalStateException("proportionGraves : fenetre vide, proportion non definie");
        }
        return (double) nbGraves / nbLogs;
    }

    @Override
    public String toString() {
        return nbGraves + "/" + nbLogs;
    }
}