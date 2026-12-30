package com.smarttraffic.simulation;

import com.smarttraffic.common.TrafficStrategy;

import java.util.function.Supplier;

/**
 * Mode comparaison : lance deux simulations identiques (même ville, même graine,
 * mêmes incidents) où seule la stratégie de feux change.
 */
public final class ComparisonRunner {

    private ComparisonRunner() { }

    /**
     * @param base            réglages communs (graine, ville, incidents...)
     * @param worldFactory    fabrique du monde des véhicules
     * @param classic         fabrique de la stratégie classique
     * @param smart           fabrique de la stratégie intelligente
     * @param durationSeconds durée simulée de chaque run
     */
    public static ComparisonResult compare(SimulationConfig base, TrafficWorldFactory worldFactory,
                                           Supplier<TrafficStrategy> classic,
                                           Supplier<TrafficStrategy> smart,
                                           double durationSeconds) {
        SimulationEngine classicRun = new SimulationEngine(
                base.withStrategy("classique", classic), worldFactory);
        SimulationEngine smartRun = new SimulationEngine(
                base.withStrategy("intelligent", smart), worldFactory);
        classicRun.runFor(durationSeconds);
        smartRun.runFor(durationSeconds);
        return new ComparisonResult(classicRun.getStats(), smartRun.getStats(),
                classicRun.getHistory(), smartRun.getHistory());
    }
}
