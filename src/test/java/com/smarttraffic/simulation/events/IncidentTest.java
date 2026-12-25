package com.smarttraffic.simulation.events;

import com.smarttraffic.model.city.City;
import com.smarttraffic.model.city.Road;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class IncidentTest {

    private Road road() {
        City city = new City("test");
        city.addIntersection("A", 0, 0);
        city.addIntersection("B", 100, 0);
        return city.addRoad("AB", "A", "B", 1, 10);
    }

    @Test
    void seTermineApresSaDuree() {
        Incident incident = new Incident(IncidentType.ACCIDENT, road(), 10, 0);
        incident.update(6);
        assertFalse(incident.isFinished());
        incident.update(6);
        assertTrue(incident.isFinished());
    }

    @Test
    void fermeOuRalentitLaRoute() {
        assertTrue(new Incident(IncidentType.ROUTE_BLOQUEE, road(), 10, 0).closesRoad());
        assertFalse(new Incident(IncidentType.TRAVAUX, road(), 10, 0.5).closesRoad());
    }

    @Test
    void refuseUneDureeNegative() {
        Road road = road();
        assertThrows(IllegalArgumentException.class,
                () -> new Incident(IncidentType.ACCIDENT, road, -1, 0));
    }
}