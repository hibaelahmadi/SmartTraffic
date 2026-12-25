package com.smarttraffic.simulation.events;

import com.smarttraffic.model.city.City;
import com.smarttraffic.model.city.Road;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class IncidentManagerTest {

    private City city;
    private Road road;

    @BeforeEach
    void setUp() {
        city = new City("test");
        city.addIntersection("A", 0, 0);
        city.addIntersection("B", 100, 0);
        road = city.addRoad("AB", "A", "B", 1, 10);
    }

    @Test
    void bloquePuisLibereLaRoute() {
        IncidentManager manager = new IncidentManager(city, new Random(1), 0);
        manager.add(new Incident(IncidentType.ACCIDENT, road, 10, 0));
        assertEquals(Set.of(road), manager.getBlockedRoads());
        manager.update(10);
        assertTrue(manager.getBlockedRoads().isEmpty());
    }

    @Test
    void lesTravauxRalentissentSansBloquer() {
        IncidentManager manager = new IncidentManager(city, new Random(1), 0);
        manager.add(new Incident(IncidentType.TRAVAUX, road, 10, 0.5));
        assertEquals(0.5, manager.getSpeedFactor(road), 0.001);
        assertTrue(manager.getBlockedRoads().isEmpty());
    }

    @Test
    void memeGraineMemesIncidents() {
        IncidentManager first = new IncidentManager(city, new Random(42), 1);
        IncidentManager second = new IncidentManager(city, new Random(42), 1);
        first.update(1);
        second.update(1);
        assertEquals(1, first.getIncidents().size());
        assertEquals(first.getIncidents().get(0).getType(),
                second.getIncidents().get(0).getType());
    }
}