package com.smarttraffic.simulation;

import com.smarttraffic.ai.SmartStrategy;
import com.smarttraffic.common.Direction;
import com.smarttraffic.common.IntersectionState;
import com.smarttraffic.common.LightState;
import com.smarttraffic.common.TrafficStrategy;
import com.smarttraffic.model.city.City;
import com.smarttraffic.model.city.Road;
import com.smarttraffic.model.city.TestCities;
import com.smarttraffic.simulation.events.Incident;
import com.smarttraffic.simulation.events.IncidentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SimulationEngineTest {

    private City city;
    private SimulationConfig config;

    @BeforeEach
    void setUp() {
        city = TestCities.simpleCrossroad();
        config = new SimulationConfig(42, city, "smart", SmartStrategy::new);
    }

    private SimulationEngine demoEngine(SimulationConfig cfg) {
        return new SimulationEngine(cfg, CityTrafficWorld.factory());
    }

    // ---------------------------------------------------------------- contrôles

    @Test
    void startsReadyAndDoesNotAdvanceBeforeStart() {
        SimulationEngine engine = demoEngine(config);
        assertEquals(SimulationEngine.Status.READY, engine.getStatus());
        engine.tick(5);
        assertEquals(0.0, engine.getElapsedSeconds(), 1e-9);
    }

    @Test
    void tickAdvancesTimeAtSelectedSpeed() {
        SimulationEngine engine = demoEngine(config);
        engine.start();
        engine.tick(2);
        assertEquals(2.0, engine.getElapsedSeconds(), 0.11);

        engine.setSpeed(5);
        engine.tick(2);
        assertEquals(12.0, engine.getElapsedSeconds(), 0.21); // 2 + 2 x 5
    }

    @Test
    void pauseFreezesTimeAndResumeContinues() {
        SimulationEngine engine = demoEngine(config);
        engine.start();
        engine.tick(1);
        double before = engine.getElapsedSeconds();

        engine.pause();
        assertEquals(SimulationEngine.Status.PAUSED, engine.getStatus());
        engine.tick(10);
        assertEquals(before, engine.getElapsedSeconds(), 1e-9);

        engine.resume();
        assertEquals(SimulationEngine.Status.RUNNING, engine.getStatus());
        engine.tick(1);
        assertTrue(engine.getElapsedSeconds() > before);
    }

    @Test
    void rejectsInvalidSpeedAndKeepsTheOldOne() {
        SimulationEngine engine = demoEngine(config);
        engine.setSpeed(2);
        assertThrows(IllegalArgumentException.class, () -> engine.setSpeed(7));
        assertEquals(2, engine.getSpeed());
    }

    @Test
    void speedSurvivesReset() {
        SimulationEngine engine = demoEngine(config);
        engine.setSpeed(5);
        engine.reset();
        assertEquals(5, engine.getSpeed());
    }

    @Test
    void negativeTickIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> demoEngine(config).tick(-1));
    }

    @Test
    void finishesAtEndHourAndRefusesToRestartWithoutReset() {
        SimulationConfig shortDay = new SimulationConfig(42, city, "smart", SmartStrategy::new, 0, 8, 8.05, 0.5);
        SimulationEngine engine = demoEngine(shortDay);
        engine.runToEnd();
        assertEquals(SimulationEngine.Status.FINISHED, engine.getStatus());
        assertEquals("08:03", engine.getTimeText());
        assertThrows(IllegalStateException.class, engine::start);

        engine.reset();
        assertEquals(SimulationEngine.Status.READY, engine.getStatus());
    }

    // ------------------------------------------------------------ reproductibilité

    @Test
    void sameSeedGivesIdenticalResults() {
        SimulationEngine a = demoEngine(config);
        SimulationEngine b = demoEngine(config);
        a.runFor(600);
        b.runFor(600);
        assertEquals(a.getStats(), b.getStats());
        assertTrue(a.getStats().spawned() > 0);
    }

    @Test
    void differentSeedGivesDifferentResults() {
        SimulationEngine a = demoEngine(config);
        SimulationEngine b = demoEngine(new SimulationConfig(43, city, "smart", SmartStrategy::new));
        a.runFor(600);
        b.runFor(600);
        assertNotEquals(a.getStats(), b.getStats());
    }

    @Test
    void resetReplaysTheSameSimulation() {
        SimulationEngine engine = demoEngine(config);
        engine.runFor(300);
        SimulationStats first = engine.getStats();

        engine.reset();
        assertEquals(0, engine.getStats().spawned());
        assertEquals(0.0, engine.getElapsedSeconds(), 1e-9);

        engine.runFor(300);
        assertEquals(first, engine.getStats());
    }

    // ------------------------------------------------------ ordre et branchements

    /** Monde factice qui note l'ordre des appels et le coefficient de trafic reçu. */
    private static final class RecordingWorld implements TrafficWorld {
        final List<String> log;
        double lastMultiplier;

        RecordingWorld(List<String> log) { this.log = log; }

        @Override public void update(double dt, WorldContext context) {
            log.add("vehicules");
            lastMultiplier = context.getSpawnMultiplier();
        }
        @Override public List<? extends VehicleView> getVehicles() { return List.of(); }
    }

    /** Stratégie factice qui note ses appels. */
    private static final class RecordingStrategy implements TrafficStrategy {
        final List<String> log;
        double totalDt;
        int calls;

        RecordingStrategy(List<String> log) { this.log = log; }

        @Override public void update(IntersectionState state, double dt) {
            log.add("feux");
            totalDt += dt;
            calls++;
        }
        @Override public LightState getStateFor(Direction d) { return LightState.ROUGE; }
    }

    @Test
    void updatesLightsBeforeVehiclesAtEachStep() {
        List<String> log = new ArrayList<>();
        RecordingStrategy strategy = new RecordingStrategy(log);
        SimulationConfig cfg = new SimulationConfig(1, city, "test", () -> strategy);
        SimulationEngine engine = new SimulationEngine(cfg, c -> new RecordingWorld(log));
        engine.runFor(0.5); // 5 pas

        assertEquals(10, log.size());
        for (int i = 0; i < log.size(); i += 2) {
            assertEquals("feux", log.get(i));
            assertEquals("vehicules", log.get(i + 1));
        }
    }

    @Test
    void everyStepGivesLightsTheFixedTimeStep() {
        RecordingStrategy strategy = new RecordingStrategy(new ArrayList<>());
        SimulationConfig cfg = new SimulationConfig(1, city, "test", () -> strategy);
        new SimulationEngine(cfg, c -> new RecordingWorld(new ArrayList<>())).runFor(10);
        // pas fixe de 0,1 s : 100 appels, et la somme des dt vaut le temps simulé
        assertEquals(100, strategy.calls, 1);
        assertEquals(10.0, strategy.totalDt, 0.2);
    }

    @Test
    void onlyIntersectionsWithEnoughRoadsGetLights() {
        SimulationEngine engine = demoEngine(config);
        SimulationSnapshot snapshot = engine.getSnapshot();
        assertEquals(1, snapshot.lights().size());
        assertTrue(snapshot.lights().containsKey(city.getIntersection("C")));
        assertEquals(4, snapshot.lights().get(city.getIntersection("C")).size());
    }

    @Test
    void givesTheRushHourMultiplierToTheWorld() {
        RecordingWorld world = new RecordingWorld(new ArrayList<>());
        new SimulationEngine(config, c -> world).runFor(1); // 8 h : heure de pointe
        assertEquals(2.0, world.lastMultiplier, 0.01);
    }

    // ------------------------------------------------------------ statistiques

    /** Monde factice : un véhicule qui attend 1 s puis disparaît (= arrivé). */
    private static final class OneVehicleWorld implements TrafficWorld {
        private final FakeVehicle vehicle;
        private int steps;

        OneVehicleWorld(Road road) { vehicle = new FakeVehicle("v1", road).waiting(0); }

        @Override public void update(double dt, WorldContext context) { steps++; }
        @Override public List<? extends VehicleView> getVehicles() {
            return steps <= 10 ? List.of(vehicle) : List.of();
        }
    }

    @Test
    void detectsSpawnWaitingAndArrivalFromTheVehicleList() {
        Road road = city.getRoad("nord_N_C");
        SimulationEngine engine = new SimulationEngine(config, c -> new OneVehicleWorld(road));
        engine.runFor(0.9); // 9 pas : le véhicule est encore là et attend
        assertEquals(1, engine.getStats().spawned());
        assertEquals(0, engine.getStats().arrived());
        assertEquals(1, engine.getStats().maxQueueLength());

        engine.runFor(0.5); // il disparaît : il est arrivé
        assertEquals(1, engine.getStats().arrived());
        assertEquals(0.9, engine.getStats().avgWaitSeconds(), 0.2);
    }

    @Test
    void producesStatsAndHistoryOnTheDemoCity() {
        SimulationEngine engine = demoEngine(config);
        engine.runFor(900);
        SimulationStats stats = engine.getStats();
        assertTrue(stats.spawned() > 100);
        assertTrue(stats.arrived() > 0);
        assertTrue(stats.throughputPerMinute() > 0);
        assertFalse(engine.getHistory().isEmpty());
    }

    @Test
    void exportsCsvFile() throws IOException {
        SimulationEngine engine = demoEngine(config);
        engine.runFor(120);
        Path file = Files.createTempFile("smarttraffic-engine", ".csv");
        try {
            engine.exportCsv(file);
            assertTrue(Files.readAllLines(file).size() >= 3);
        } finally {
            Files.deleteIfExists(file);
        }
    }

    // --------------------------------------------------------------- incidents

    @Test
    void engineUpdatesTheIncidentManager() {
        SimulationEngine engine = demoEngine(config);
        Road road = city.getRoad("nord_N_C");
        engine.getIncidentManager().add(new Incident(IncidentType.ACCIDENT, road, 5, 0));
        assertTrue(engine.getIncidentManager().getBlockedRoads().contains(road));

        engine.runFor(6); // l'incident dure 5 s : le moteur a fait avancer son temps
        assertTrue(engine.getIncidentManager().getBlockedRoads().isEmpty());
    }

    @Test
    void snapshotShowsActiveIncidents() {
        SimulationEngine engine = demoEngine(config);
        engine.getIncidentManager().add(
                new Incident(IncidentType.TRAVAUX, city.getRoad("est_E_C"), 60, 0.5));
        engine.runFor(1);
        SimulationSnapshot snapshot = engine.getSnapshot();
        assertEquals(1, snapshot.incidents().size());
        assertEquals("08:00", snapshot.time());
        assertEquals(SimulationEngine.Status.RUNNING, snapshot.status());
    }

    @Test
    void randomIncidentsAreReproducible() {
        SimulationConfig withIncidents = new SimulationConfig(42, city, "smart", SmartStrategy::new,
                0.05, 8, 18, 0.1);
        SimulationEngine a = demoEngine(withIncidents);
        SimulationEngine b = demoEngine(withIncidents);
        a.runFor(300);
        b.runFor(300);
        assertEquals(a.getIncidentManager().getIncidents().size(), b.getIncidentManager().getIncidents().size());
        assertEquals(a.getStats(), b.getStats());
    }
}
