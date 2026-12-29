package com.smarttraffic.simulation;

import java.util.List;

/** Résultat d'une comparaison : les KPI finaux et l'historique de chaque mode. */
public record ComparisonResult(SimulationStats classic, SimulationStats smart,
                               List<SimulationStats> classicHistory,
                               List<SimulationStats> smartHistory) {

    /** Gain de temps d'attente moyen du mode intelligent, en % (positif = mieux). */
    public double waitImprovementPercent() {
        if (classic.avgWaitSeconds() == 0) {
            return 0;
        }
        return (classic.avgWaitSeconds() - smart.avgWaitSeconds()) / classic.avgWaitSeconds() * 100;
    }
}
