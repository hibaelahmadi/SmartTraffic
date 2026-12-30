package com.smarttraffic.simulation;

import com.smarttraffic.common.TrafficStrategy;
import com.smarttraffic.model.city.City;

import java.util.Objects;
import java.util.Random;
import java.util.function.Supplier;

/**
 * Réglages d'une simulation : graine aléatoire, ville et stratégie de feux.
 *
 * <p>Écart avec le contrat du jour 1 : on stocke une <b>fabrique</b> de stratégies
 * ({@code Supplier}) et non une seule instance, car une stratégie garde un état et
 * il en faut une par intersection (et une neuve à chaque réinitialisation).
 */
public final class SimulationConfig {

    private final long seed;
    private final City city;
    private final String strategyName;
    private final Supplier<TrafficStrategy> strategyFactory;
    private final double incidentProbabilityPerSecond;
    private final double startHour;
    private final double endHour;
    private final double timeStep;

    /** Réglages par défaut : pas d'incident aléatoire, de 8 h à 18 h, pas de 0,1 s. */
    public SimulationConfig(long seed, City city, String strategyName,
                            Supplier<TrafficStrategy> strategyFactory) {
        this(seed, city, strategyName, strategyFactory, 0, 8, 18, 0.1);
    }

    public SimulationConfig(long seed, City city, String strategyName,
                            Supplier<TrafficStrategy> strategyFactory,
                            double incidentProbabilityPerSecond,
                            double startHour, double endHour, double timeStep) {
        this.seed = seed;
        this.city = Objects.requireNonNull(city, "city");
        this.strategyName = Objects.requireNonNull(strategyName, "strategyName");
        this.strategyFactory = Objects.requireNonNull(strategyFactory, "strategyFactory");
        if (incidentProbabilityPerSecond < 0 || incidentProbabilityPerSecond > 1) {
            throw new IllegalArgumentException("Probabilité d'incident invalide : "
                    + incidentProbabilityPerSecond);
        }
        if (startHour < 0 || endHour <= startHour || endHour > 24) {
            throw new IllegalArgumentException("Plage horaire invalide : " + startHour + "-" + endHour);
        }
        if (!(timeStep > 0 && timeStep <= 1)) {
            throw new IllegalArgumentException("Le pas de temps doit être dans ]0 ; 1] : " + timeStep);
        }
        this.incidentProbabilityPerSecond = incidentProbabilityPerSecond;
        this.startHour = startHour;
        this.endHour = endHour;
        this.timeStep = timeStep;
    }

    /**
     * Même simulation, autre stratégie : c'est ce qui permet la comparaison
     * classique / intelligent avec la même graine, la même ville et les mêmes incidents.
     */
    public SimulationConfig withStrategy(String name, Supplier<TrafficStrategy> factory) {
        return new SimulationConfig(seed, city, name, factory,
                incidentProbabilityPerSecond, startHour, endHour, timeStep);
    }

    /**
     * Crée un générateur aléatoire à graine fixe pour un usage précis
     * (par exemple "vehicles" ou "incidents"). Chaque usage a son propre flux : ajouter
     * des tirages à l'un ne change pas les résultats des autres.
     */
    public Random newRandom(String purpose) {
        return new Random(seed ^ ((long) purpose.hashCode() * 0x9E3779B97F4A7C15L));
    }

    public long getSeed() { return seed; }
    public City getCity() { return city; }
    public String getStrategyName() { return strategyName; }
    public TrafficStrategy newStrategy() { return strategyFactory.get(); }
    public double getIncidentProbabilityPerSecond() { return incidentProbabilityPerSecond; }
    public double getStartHour() { return startHour; }
    public double getEndHour() { return endHour; }
    public double getTimeStep() { return timeStep; }
}
