package com.smarttraffic.simulation;

import com.smarttraffic.common.Direction;
import com.smarttraffic.common.IntersectionState;
import com.smarttraffic.common.LightState;
import com.smarttraffic.common.TrafficStrategy;
import com.smarttraffic.model.city.Intersection;
import com.smarttraffic.model.city.Road;
import com.smarttraffic.simulation.events.IncidentManager;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Moteur de simulation (Java pur, aucune dépendance JavaFX).
 *
 * <p>L'interface appelle {@link #tick(double)} à chaque image avec le temps réel écoulé.
 * Le moteur le convertit en temps de simulation (vitesse x1, x2, x5) puis le découpe en
 * pas fixes ({@link SimulationConfig#getTimeStep()}), pour que le résultat ne dépende
 * pas du nombre d'images par seconde : même graine = mêmes résultats.
 *
 * <p>Ordre d'un pas : feux, puis véhicules, puis incidents, puis statistiques.
 */
public class SimulationEngine {

    /** États du moteur. */
    public enum Status { READY, RUNNING, PAUSED, FINISHED }

    /** Une intersection n'a des feux que si au moins 3 routes y arrivent. */
    private static final int MIN_ROADS_FOR_LIGHTS = 3;
    private static final int MAX_STEPS_PER_TICK = 1000;
    private static final double SAMPLE_INTERVAL = 10; // un point d'historique toutes les 10 s

    private final SimulationConfig config;
    private final TrafficWorldFactory worldFactory;
    private final WorldContext context = new Context();

    private SimulationClock clock;
    private TrafficWorld world;
    private IncidentManager incidentManager;
    private DefaultStatsCollector stats;
    private Map<Intersection, TrafficStrategy> strategies;
    private Map<Intersection, IntersectionState> states;
    private Map<String, VehicleView> lastSeen;
    private Set<String> known;
    private Set<String> arrivedIds;
    private double accumulator;
    private int speed = 1;
    private Status status;

    public SimulationEngine(SimulationConfig config, TrafficWorldFactory worldFactory) {
        this.config = config;
        this.worldFactory = worldFactory;
        reset();
    }

    // ---------------------------------------------------------------- contrôles

    /** Démarre ou reprend la simulation. */
    public void start() {
        if (status == Status.FINISHED) {
            throw new IllegalStateException("La simulation est terminée : appelez reset()");
        }
        status = Status.RUNNING;
    }

    /** Met en pause (sans effet si la simulation ne tourne pas). */
    public void pause() {
        if (status == Status.RUNNING) {
            status = Status.PAUSED;
        }
    }

    /** Reprend après une pause. */
    public void resume() {
        if (status == Status.PAUSED) {
            status = Status.RUNNING;
        }
    }

    /**
     * Remet tout à zéro : horloge, véhicules, incidents, feux et statistiques.
     * Comme les générateurs aléatoires sont recréés avec la même graine,
     * la simulation rejouée est identique.
     */
    public void reset() {
        clock = new SimulationClock(config.getStartHour(), config.getEndHour());
        clock.setSpeed(speed);
        incidentManager = new IncidentManager(config.getCity(), config.newRandom("incidents"),
                config.getIncidentProbabilityPerSecond());
        world = worldFactory.create(config);
        stats = new DefaultStatsCollector(SAMPLE_INTERVAL);
        strategies = new LinkedHashMap<>();
        for (Intersection i : config.getCity().getIntersections()) {
            if (i.getIncomingRoads().size() >= MIN_ROADS_FOR_LIGHTS) {
                strategies.put(i, config.newStrategy()); // une stratégie neuve par intersection
            }
        }
        states = new LinkedHashMap<>();
        lastSeen = new LinkedHashMap<>();
        known = new HashSet<>();
        arrivedIds = new HashSet<>();
        accumulator = 0;
        status = Status.READY;
    }

    /** Change la vitesse : 1, 2 ou 5. */
    public void setSpeed(int speed) {
        clock.setSpeed(speed); // lève IllegalArgumentException si la valeur est refusée
        this.speed = speed;
    }

    // ------------------------------------------------------------------- boucle

    /**
     * À appeler à chaque image par l'interface.
     *
     * @param realDt temps réel écoulé depuis l'appel précédent, en secondes
     */
    public void tick(double realDt) {
        if (realDt < 0) {
            throw new IllegalArgumentException("dt doit être >= 0 : " + realDt);
        }
        if (status != Status.RUNNING) {
            return;
        }
        double step = config.getTimeStep();
        accumulator = Math.min(accumulator + realDt * clock.getSpeed(), MAX_STEPS_PER_TICK * step);
        while (accumulator >= step && status == Status.RUNNING) {
            step();
            accumulator -= step;
        }
    }

    /** Version sans interface : simule {@code seconds} secondes d'un coup (vitesse ignorée). */
    public void runFor(double seconds) {
        start();
        double target = clock.getElapsedSeconds() + seconds;
        while (status == Status.RUNNING && clock.getElapsedSeconds() < target - 1e-9) {
            step();
        }
    }

    /** Version sans interface : simule jusqu'à l'heure de fin. */
    public void runToEnd() {
        start();
        while (status == Status.RUNNING) {
            step();
        }
    }

    /** Un pas de simulation de durée fixe. */
    private void step() {
        double dt = config.getTimeStep();
        clock.advance(dt);

        // 1. Les feux : chacun reçoit la photographie de son intersection
        for (Map.Entry<Intersection, TrafficStrategy> e : strategies.entrySet()) {
            IntersectionState state = IntersectionSnapshot.of(e.getKey(), world.getVehicles());
            states.put(e.getKey(), state);
            e.getValue().update(state, dt);
        }
        // 2. Les véhicules
        world.update(dt, context);
        // 3. Les incidents (accidents, travaux, routes bloquées)
        incidentManager.update(dt);
        // 4. Les statistiques
        updateStats(dt);

        if (clock.isFinished()) {
            status = Status.FINISHED;
        }
    }

    private void updateStats(double dt) {
        double time = clock.getElapsedSeconds();
        Map<String, VehicleView> current = new LinkedHashMap<>();
        Map<Road, Integer> queues = new HashMap<>();

        for (VehicleView v : world.getVehicles()) {
            current.put(v.getId(), v);
            if (known.add(v.getId())) {
                stats.onVehicleSpawned(v, time);
            }
            if (v.hasArrived() && arrivedIds.add(v.getId())) {
                stats.onVehicleArrived(v, time);
            }
            if (v.isWaiting() && !v.hasArrived()) {
                stats.onVehicleWaiting(v, dt);
                queues.merge(v.getCurrentRoad(), 1, Integer::sum);
            }
        }
        // Un véhicule qui a disparu de la liste est arrivé
        for (Map.Entry<String, VehicleView> e : lastSeen.entrySet()) {
            if (!current.containsKey(e.getKey()) && arrivedIds.add(e.getKey())) {
                stats.onVehicleArrived(e.getValue(), time);
            }
        }
        lastSeen = current;

        int maxQueue = queues.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        stats.onTick(time, maxQueue);
    }

    // ------------------------------------------------------ lecture pour l'interface

    /** Photographie complète de l'état courant, prête à dessiner. */
    public SimulationSnapshot getSnapshot() {
        Map<Intersection, Map<Direction, LightState>> lights = new LinkedHashMap<>();
        for (Map.Entry<Intersection, TrafficStrategy> e : strategies.entrySet()) {
            Map<Direction, LightState> byDirection = new EnumMap<>(Direction.class);
            for (Direction d : Direction.values()) {
                byDirection.put(d, e.getValue().getStateFor(d));
            }
            lights.put(e.getKey(), byDirection);
        }
        return new SimulationSnapshot(clock.format(), clock.getHour(), clock.getSpeed(), status,
                List.copyOf(world.getVehicles()), lights,
                List.copyOf(incidentManager.getIncidents()),
                Map.copyOf(states), stats.getSnapshot());
    }

    /** KPI courants. */
    public SimulationStats getStats() { return stats.getSnapshot(); }

    /** Historique des KPI, pour les graphiques de comparaison. */
    public List<SimulationStats> getHistory() { return new ArrayList<>(stats.getHistory()); }

    /** Export CSV de l'historique (bouton d'export de P7). */
    public void exportCsv(Path file) { stats.exportCsv(file); }

    /** Gestionnaire d'incidents : P7 s'en sert pour ajouter un accident ou des travaux au clic. */
    public IncidentManager getIncidentManager() { return incidentManager; }

    public Status getStatus() { return status; }
    public int getSpeed() { return clock.getSpeed(); }
    public String getTimeText() { return clock.format(); }
    public double getElapsedSeconds() { return clock.getElapsedSeconds(); }
    public SimulationConfig getConfig() { return config; }

    /** Contexte fourni au monde des véhicules. */
    private final class Context implements WorldContext {
        @Override public double getSpawnMultiplier() {
            return TrafficProfile.spawnMultiplier(clock.getHour());
        }
        @Override public TrafficStrategy getStrategy(Intersection i) {
            return strategies.get(i);
        }
        @Override public Set<Road> getBlockedRoads() { return incidentManager.getBlockedRoads(); }
        @Override public double getSpeedFactor(Road road) { return incidentManager.getSpeedFactor(road); }
    }
}
