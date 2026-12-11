package ma.gestionlogs.service;

import java.time.Duration;
import java.util.Optional;
import ma.gestionlogs.model.AnomalyLevel;
import java.util.Collection;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Toutes les valeurs ont un defaut ; on les change avec les setters, sans toucher a l'algorithme.
 *
 * A configurer AVANT de lancer l'analyse : l'objet n'est pas prevu pour etre modifie
 * pendant qu'un thread l'utilise.
 */
public class AnomalyDetectionConfig {

    private Duration dureeFenetre = Duration.ofSeconds(60);  
    private int nbFenetresReference = 60;                     
    private int minFenetresReference = 10;                   
    private int minLogsFenetre = 5;                           
    private double seuilZ = 3.0;                              
    private double seuilZHigh = 4.0;                          
    private double seuilZCritical = 5.0;                      
    private double zMax = 6.0;                                
    private double ecartTypeMinVolume = 1.0;
    private Set<String> severitesElevees =                    
            Set.of("EMERGENCY", "ALERT", "CRITICAL", "ERROR");
    private int minLogsGraves = 3;                           
    private double ecartTypeMinProportion = 0.05;
    private Duration periodeAnalyse = Duration.ofSeconds(60);    

    // ---------- Lecture ----------

    public Duration getDureeFenetre() { return dureeFenetre; }
    public int getNbFenetresReference() { return nbFenetresReference; }
    public int getMinFenetresReference() { return minFenetresReference; }
    public int getMinLogsFenetre() { return minLogsFenetre; }
    public double getSeuilZ() { return seuilZ; }
    public double getSeuilZHigh() { return seuilZHigh; }
    public double getSeuilZCritical() { return seuilZCritical; }
    public double getZMax() { return zMax; }
    public double getEcartTypeMinVolume() { return ecartTypeMinVolume; }
    public Set<String> getSeveritesElevees() { return severitesElevees; }
    public int getMinLogsGraves() { return minLogsGraves; }
    public double getEcartTypeMinProportion() { return ecartTypeMinProportion; }
    public Duration getPeriodeAnalyse() { return periodeAnalyse; }

    // ---------- Modification (chaque setter refuse une valeur absurde) ----------

    public void setDureeFenetre(Duration dureeFenetre) {
        if (dureeFenetre == null || dureeFenetre.isZero() || dureeFenetre.isNegative()) {
            throw new IllegalArgumentException("dureeFenetre doit etre une duree > 0");
        }
        this.dureeFenetre = dureeFenetre;
    }

    public void setNbFenetresReference(int nbFenetresReference) {
        exigerPositif(nbFenetresReference, "nbFenetresReference");
        this.nbFenetresReference = nbFenetresReference;
    }

    public void setMinFenetresReference(int minFenetresReference) {
        exigerPositif(minFenetresReference, "minFenetresReference");
        this.minFenetresReference = minFenetresReference;
    }

    public void setMinLogsFenetre(int minLogsFenetre) {
        exigerPositif(minLogsFenetre, "minLogsFenetre");
        this.minLogsFenetre = minLogsFenetre;
    }

    public void setSeuilZ(double seuilZ) {
        exigerPositif(seuilZ, "seuilZ");
        this.seuilZ = seuilZ;
    }

    public void setSeuilZHigh(double seuilZHigh) {
        exigerPositif(seuilZHigh, "seuilZHigh");
        this.seuilZHigh = seuilZHigh;
    }

    public void setSeuilZCritical(double seuilZCritical) {
        exigerPositif(seuilZCritical, "seuilZCritical");
        this.seuilZCritical = seuilZCritical;
    }

    public void setZMax(double zMax) {
        exigerPositif(zMax, "zMax");
        this.zMax = zMax;
    }

    public void setEcartTypeMinVolume(double ecartTypeMinVolume) {
        exigerPositif(ecartTypeMinVolume, "ecartTypeMinVolume");
        this.ecartTypeMinVolume = ecartTypeMinVolume;
    }
    
    public void setSeveritesElevees(Collection<String> severites) {
        if (severites == null) {
            throw new IllegalArgumentException("severitesElevees ne peut pas etre null");
        }
        Set<String> nettoyees = severites.stream()
                .filter(severite -> severite != null && !severite.isBlank())
                .map(severite -> severite.trim().toUpperCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
        if (nettoyees.isEmpty()) {
            throw new IllegalArgumentException("severitesElevees doit contenir au moins une severite");
        }
        this.severitesElevees = nettoyees;
    }
    
    public void setMinLogsGraves(int minLogsGraves) {
        exigerPositif(minLogsGraves, "minLogsGraves");
        this.minLogsGraves = minLogsGraves;
    }

    public void setEcartTypeMinProportion(double ecartTypeMinProportion) {
        exigerPositif(ecartTypeMinProportion, "ecartTypeMinProportion");
        this.ecartTypeMinProportion = ecartTypeMinProportion;
    }
    
    public void setPeriodeAnalyse(Duration periodeAnalyse) {
        if (periodeAnalyse == null || periodeAnalyse.isZero() || periodeAnalyse.isNegative()) {
            throw new IllegalArgumentException("periodeAnalyse doit etre une duree > 0");
        }
        this.periodeAnalyse = periodeAnalyse;
    }

    // ---------- Coherence et niveaux ----------

    /**
     * A appeler avant de lancer l'analyse : verifie que les parametres se tiennent entre eux.
     *
     * @throws IllegalArgumentException si la configuration est incoherente
     */
    public void verifierCoherence() {
        if (minFenetresReference > nbFenetresReference) {
            throw new IllegalArgumentException(
                    "minFenetresReference (" + minFenetresReference
                            + ") ne peut pas depasser nbFenetresReference (" + nbFenetresReference + ")");
        }
        if (!(seuilZ <= seuilZHigh && seuilZHigh <= seuilZCritical)) {
            throw new IllegalArgumentException(
                    "Il faut seuilZ <= seuilZHigh <= seuilZCritical (recu : "
                            + seuilZ + ", " + seuilZHigh + ", " + seuilZCritical + ")");
        }
    }

    /**
     * Niveau correspondant a un z : CRITICAL si z >= seuilZCritical, HIGH si z >= seuilZHigh,
     * MEDIUM si z >= seuilZ. Vide si z est sous le seuil : ce n'est pas une anomalie.
     */
    public Optional<AnomalyLevel> niveauPourZ(double z) {
        if (z >= seuilZCritical) {
            return Optional.of(AnomalyLevel.CRITICAL);
        }
        if (z >= seuilZHigh) {
            return Optional.of(AnomalyLevel.HIGH);
        }
        if (z >= seuilZ) {
            return Optional.of(AnomalyLevel.MEDIUM);
        }
        return Optional.empty();
    }

    private static void exigerPositif(double valeur, String nom) {
        if (valeur <= 0) {
            throw new IllegalArgumentException(nom + " doit etre > 0 (recu : " + valeur + ")");
        }
    }
}