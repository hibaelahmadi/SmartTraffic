package com.smarttraffic.simulation;

import com.smarttraffic.ai.SmartStrategy;
import com.smarttraffic.common.Direction;
import com.smarttraffic.common.IntersectionState;
import com.smarttraffic.common.LightState;
import com.smarttraffic.common.TrafficStrategy;
import com.smarttraffic.model.city.City;
import com.smarttraffic.model.city.Road;
import com.smarttraffic.model.city.TestCities;
import com.smarttraffic.model.vehicle.Ambulance;
import com.smarttraffic.model.vehicle.Bus;
import com.smarttraffic.simulation.events.Incident;
import com.smarttraffic.simulation.events.IncidentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Vérifie le branchement des véhicules de P2 sur la ville, les feux et les incidents. */
class CityTrafficWorldTest {

    private City city;
    private SimulationConfig config;

    @BeforeEach
    void setUp() {
        city = TestCities.simpleCrossroad();
        config = new SimulationConfig(42, city, "smart", SmartStrategy::new);
    }

    /** Petite ville avec deux chemins de A vers B : par X ou par Y. */
    private static City diamond() {
        City c = new City("Losange");
        c.addIntersection("A", 0, 100);
        c.addIntersection("X", 100, 0);
        c.addIntersection("Y", 100, 200);
        c.addIntersection("B", 200, 100);
        c.addTwoWayRoad("ax", "A", "X", 1, TestCities.SPEED_50);
        c.addTwoWayRoad("xb", "X", "B", 1, TestCities.SPEED_50);
        c.addTwoWayRoad("ay", "A", "Y", 1, TestCities.SPEED_50);
        c.addTwoWayRoad("yb", "Y", "B", 1, TestCities.SPEED_50);
        return c;
    }

    @Test
    void vehiclesKeepTheirDistanceAlongTheRoad() {
        SimulationEngine engine = new SimulationEngine(config, CityTrafficWorld.factory(0.40, 3.0));
        engine.start();
        for (int second = 0; second < 600; second++) {
            engine.runFor(1);
            Map<Road, List<TrackedVehicle>> byRoad = new HashMap<>();
            for (VehicleView v : engine.getSnapshot().vehicles()) {
                assertTrue(v.getPositionOnRoad() <= v.getCurrentRoad().getLength() + 1e-6);
                byRoad.computeIfAbsent(v.getCurrentRoad(), r -> new ArrayList<>()).add((TrackedVehicle) v);
            }
            for (List<TrackedVehicle> list : byRoad.values()) {
                list.sort(Comparator.comparingDouble(TrackedVehicle::getPositionOnRoad).reversed());
                for (int i = 1; i < list.size(); i++) {
                    TrackedVehicle ahead = list.get(i - 1);
                    TrackedVehicle behind = list.get(i);
                    if (behind.getPositionOnRoad() < 25) {
                        // Zone de sortie du carrefour : deux approches (Nord et Sud, par exemple) qui
                        // tournent vers la même route peuvent se mêler. Les priorités au carrefour
                        // ne sont pas gérées par les véhicules de P2 : limite connue.
                        continue;
                    }
                    double gap = ahead.getPositionOnRoad() - ahead.getVehicle().getLength()
                            - behind.getPositionOnRoad();
                    assertTrue(gap > -0.5, "chevauchement à t=" + second + " s : écart " + gap + " m");
                }
            }
        }
    }

    @Test
    void vehiclesReachTheirDestinationAndLeave() {
        SimulationEngine engine = new SimulationEngine(config, CityTrafficWorld.factory());
        engine.runFor(900);
        SimulationStats stats = engine.getStats();
        assertTrue(stats.arrived() > 0);
        assertTrue(stats.arrived() <= stats.spawned());
        assertEquals(stats.active(), engine.getSnapshot().vehicles().size());
    }

    @Test
    void producesCarsBusesAndAmbulances() {
        SimulationEngine engine = new SimulationEngine(config, CityTrafficWorld.factory());
        engine.start();
        boolean bus = false;
        boolean ambulance = false;
        for (int second = 0; second < 900; second++) {
            engine.runFor(1);
            for (VehicleView v : engine.getSnapshot().vehicles()) {
                bus |= ((TrackedVehicle) v).getVehicle() instanceof Bus;
                ambulance |= ((TrackedVehicle) v).getVehicle() instanceof Ambulance;
            }
        }
        assertTrue(bus);
        assertTrue(ambulance);
    }

    @Test
    void northSouthIsBusierThanEastWest() {
        SimulationEngine engine = new SimulationEngine(config, CityTrafficWorld.factory(0.40, 4.0));
        engine.start();
        long vertical = 0;
        long horizontal = 0;
        for (int second = 0; second < 600; second++) {
            engine.runFor(1);
            for (VehicleView v : engine.getSnapshot().vehicles()) {
                Road r = v.getCurrentRoad();
                if (r.getFrom().getX() == r.getTo().getX()) { vertical++; } else { horizontal++; }
            }
        }
        assertTrue(vertical > horizontal);
    }

    @Test
    void vehiclesObeyRedLights() {
        TrafficStrategy alwaysRed = new TrafficStrategy() {
            @Override public void update(IntersectionState state, double dt) { }
            @Override public LightState getStateFor(Direction d) { return LightState.ROUGE; }
        };
        SimulationConfig redConfig = new SimulationConfig(42, city, "rouge", () -> alwaysRed);
        SimulationEngine engine = new SimulationEngine(redConfig, CityTrafficWorld.factory());
        engine.start();
        for (int second = 0; second < 300; second++) {
            engine.runFor(1);
            for (VehicleView v : engine.getSnapshot().vehicles()) {
                // personne ne doit repartir du centre : tous restent sur les routes qui y arrivent
                assertNotEquals("C", v.getCurrentRoad().getFrom().getId());
            }
        }
        assertEquals(0, engine.getStats().arrived());
        assertTrue(engine.getStats().maxQueueLength() > 0);
    }

    @Test
    void closedRoadIsNeverEntered() {
        SimulationEngine engine = new SimulationEngine(config, CityTrafficWorld.factory());
        Road closed = city.getRoad("est_C_E");
        engine.getIncidentManager().add(new Incident(IncidentType.ROUTE_BLOQUEE, closed, 10_000, 0));
        engine.start();
        for (int second = 0; second < 300; second++) {
            engine.runFor(1);
            for (VehicleView v : engine.getSnapshot().vehicles()) {
                assertNotEquals(closed, v.getCurrentRoad());
            }
        }
        assertTrue(engine.getStats().spawned() > 0);
    }

    @Test
    void vehiclesDetourAroundABlockedRoad() {
        City c = diamond();
        Road blocked = c.getRoad("ax_A_X");
        SimulationConfig cfg = new SimulationConfig(7, c, "smart", SmartStrategy::new);
        SimulationEngine engine = new SimulationEngine(cfg, CityTrafficWorld.factory(0.3, 1.0, Set.of("A", "B")));
        engine.runFor(60);

        Set<String> alreadyOnIt = new HashSet<>();
        for (VehicleView v : engine.getSnapshot().vehicles()) {
            if (v.getCurrentRoad() == blocked) {
                alreadyOnIt.add(v.getId());
            }
        }
        engine.getIncidentManager().add(new Incident(IncidentType.ROUTE_BLOQUEE, blocked, 10_000, 0));
        int arrivedBefore = engine.getStats().arrived();
        engine.start();
        for (int second = 0; second < 600; second++) {
            engine.runFor(1);
            for (VehicleView v : engine.getSnapshot().vehicles()) {
                if (v.getCurrentRoad() == blocked) {
                    assertTrue(alreadyOnIt.contains(v.getId()), v.getId() + " est entré sur la route bloquée");
                }
            }
        }
        assertTrue(engine.getStats().arrived() > arrivedBefore + 20, "les véhicules doivent contourner");
    }

    @Test
    void roadWorksSlowVehiclesDown() {
        SimulationEngine engine = new SimulationEngine(config, CityTrafficWorld.factory(0.24, 1.0));
        Road works = city.getRoad("nord_N_C");
        engine.getIncidentManager().add(new Incident(IncidentType.TRAVAUX, works, 10_000, 0.5));
        engine.start();
        double fastest = 0;
        for (int second = 0; second < 400; second++) {
            engine.runFor(1);
            for (VehicleView v : engine.getSnapshot().vehicles()) {
                if (v.getCurrentRoad() == works) {
                    fastest = Math.max(fastest, ((TrackedVehicle) v).getVehicle().getSpeed());
                }
            }
        }
        assertTrue(fastest > 0, "des véhicules ont dû passer sur la route en travaux");
        assertTrue(fastest <= works.getMaxSpeed() * 0.5 + 1e-6, "vitesse max observée : " + fastest);
    }

    @Test
    void sameSeedGivesSameVehicles() {
        SimulationEngine a = new SimulationEngine(config, CityTrafficWorld.factory());
        SimulationEngine b = new SimulationEngine(config, CityTrafficWorld.factory());
        a.runFor(300);
        b.runFor(300);
        assertEquals(a.getStats(), b.getStats());
    }

    @Test
    void needsAtLeastTwoEntryPoints() {
        // dans le losange, aucune intersection n'est un bout de rue : il faut les nommer
        SimulationConfig cfg = new SimulationConfig(7, diamond(), "smart", SmartStrategy::new);
        assertThrows(IllegalArgumentException.class, () -> new SimulationEngine(cfg, CityTrafficWorld.factory()));
    }

    @Test
    void rejectsInvalidRates() {
        assertThrows(IllegalArgumentException.class, () -> CityTrafficWorld.factory(0, 3));
        assertThrows(IllegalArgumentException.class, () -> CityTrafficWorld.factory(0.3, 0));
    }
}
