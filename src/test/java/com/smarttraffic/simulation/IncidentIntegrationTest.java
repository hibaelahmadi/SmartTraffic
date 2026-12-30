package com.smarttraffic.simulation;

import com.smarttraffic.ai.SmartStrategy;
import com.smarttraffic.model.city.City;
import com.smarttraffic.model.city.Road;
import com.smarttraffic.model.city.TestCities;
import com.smarttraffic.simulation.events.Incident;
import com.smarttraffic.simulation.events.IncidentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Vérifie l'effet des incidents (P6) sur les véhicules dans le moteur complet. */
class IncidentIntegrationTest {

    private City city;
    private SimulationEngine engine;
    private double step;

    @BeforeEach
    void setUp() {
        // Deux chemins de A vers B : par X ou par Y
        city = new City("Losange");
        city.addIntersection("A", 0, 100);
        city.addIntersection("X", 100, 0);
        city.addIntersection("Y", 100, 200);
        city.addIntersection("B", 200, 100);
        city.addTwoWayRoad("ax", "A", "X", 1, TestCities.SPEED_50);
        city.addTwoWayRoad("xb", "X", "B", 1, TestCities.SPEED_50);
        city.addTwoWayRoad("ay", "A", "Y", 1, TestCities.SPEED_50);
        city.addTwoWayRoad("yb", "Y", "B", 1, TestCities.SPEED_50);
        SimulationConfig config = new SimulationConfig(42, city, "smart", SmartStrategy::new);
        engine = new SimulationEngine(config,
                CityTrafficWorld.factory(0.4, 1.0, Set.of("A", "B")));
        step = config.getTimeStep();
    }

    private Road road(String from, String to) {
        return city.getRoads().stream()
                .filter(r -> r.getFrom().getId().equals(from) && r.getTo().getId().equals(to))
                .findFirst().orElseThrow();
    }

    /** Première route du trajet de A vers B choisi par Dijkstra. */
    private Road firstRoad() {
        return new com.smarttraffic.model.routing.DijkstraPathFinder()
                .findRoute(city.getIntersection("A"), city.getIntersection("B"), Set.of())
                .getRoads().get(0);
    }

    /** Avance jusqu'à trouver un véhicule qui roule au début de la route. */
    private TrackedVehicle waitForVehicleOn(Road road) {
        for (int i = 0; i < 100_000; i++) {
            engine.runFor(step);
            for (VehicleView view : engine.getSnapshot().vehicles()) {
                TrackedVehicle tv = (TrackedVehicle) view;
                if (tv.getCurrentRoad() == road && tv.getVehicle().getSpeed() > 1
                        && tv.getPositionOnRoad() < road.getLength() / 2) {
                    return tv;
                }
            }
        }
        return fail("Aucun véhicule sur la route");
    }

    private void add(IncidentType type, Road road, double duration, double factor) {
        engine.getIncidentManager().add(new Incident(type, road, duration, factor));
    }

    @Test
    void unVehiculeContourneUneRouteFermee() {
        Road first = firstRoad();
        TrackedVehicle tv = waitForVehicleOn(first);
        Road closed = road(first.getTo().getId(), "B");
        assertTrue(tv.getVehicle().getRoute().getRoads().contains(closed));

        add(IncidentType.ROUTE_BLOQUEE, closed, 300, 0);
        engine.runFor(step);

        assertFalse(tv.getVehicle().getRoute().getRoads().contains(closed));
    }

    @Test
    void lesTravauxRalentissentLeVehicule() {
        Road first = firstRoad();
        TrackedVehicle tv = waitForVehicleOn(first);

        add(IncidentType.TRAVAUX, first, 300, 0.5);
        engine.runFor(step);

        assertTrue(tv.getVehicle().getSpeed() <= first.getMaxSpeed() * 0.5 + 1e-6);
    }

    @Test
    void leVehiculeRepartQuandLAccidentDisparait() {
        Road first = firstRoad();
        TrackedVehicle tv = waitForVehicleOn(first);

        add(IncidentType.ACCIDENT, first, 10, 0);
        engine.runFor(2);
        double stoppedAt = tv.getPositionOnRoad();
        assertEquals(0, tv.getVehicle().getSpeed(), 1e-6);

        engine.runFor(12);

        assertTrue(engine.getIncidentManager().getIncidents().isEmpty());
        assertTrue(tv.getCurrentRoad() != first || tv.getPositionOnRoad() > stoppedAt);
    }
}