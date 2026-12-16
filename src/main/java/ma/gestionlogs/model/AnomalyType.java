package ma.gestionlogs.model;

/**
 * Nature d'une anomalie detectee.
 */
public enum AnomalyType {

    /** Pic de frequence : beaucoup plus de logs que d'habitude dans une fenetre de temps. */
    FREQUENCY_SPIKE,

    /** Concentration anormale de logs de severite elevee (ERROR, CRITICAL, ALERT, EMERGENCY). */
    HIGH_SEVERITY_CONCENTRATION
}