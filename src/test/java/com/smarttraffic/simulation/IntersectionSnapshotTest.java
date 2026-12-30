package com.smarttraffic.simulation;

import com.smarttraffic.common.Direction;
import com.smarttraffic.model.city.City;
import com.smarttraffic.model.city.Intersection;
import com.smarttraffic.model.city.Road;
import com.smarttraffic.model.city.TestCities;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class IntersectionSnapshotTest {

    private City city;
    private Intersection center;
    private Road fromNorth;
    private Road fromEast;
    private Road fromSouth;

    @BeforeEach
    void setUp() {
        city = TestCities.simpleCrossroad();
        center = city.getIntersection("C");
        fromNorth = city.getRoad("nord_N_C");
        fromEast = city.getRoad("est_E_C");
        fromSouth = city.getRoad("sud_S_C");
    }

    @Test
    void emptyIntersectionHasNoQueue() {
        IntersectionSnapshot s = IntersectionSnapshot.of(center, List.of());
        for (Direction d : Direction.values()) {
            assertEquals(0, s.getWaitingCount(d));
            assertEquals(0.0, s.getTotalWaitTime(d), 1e-9);
            assertEquals(0.0, s.getMaxWaitTime(d), 1e-9);
        }
        assertFalse(s.hasAmbulanceApproaching());
        assertNull(s.getAmbulanceDirection());
    }

    @Test
    void countsWaitingVehiclesPerDirection() {
        List<VehicleView> vehicles = List.of(
                new FakeVehicle("a", fromNorth).waiting(10),
                new FakeVehicle("b", fromNorth).waiting(30),
                new FakeVehicle("c", fromEast).waiting(5));
        IntersectionSnapshot s = IntersectionSnapshot.of(center, vehicles);

        assertEquals(2, s.getWaitingCount(Direction.NORD));
        assertEquals(40.0, s.getTotalWaitTime(Direction.NORD), 1e-9);
        assertEquals(30.0, s.getMaxWaitTime(Direction.NORD), 1e-9);
        assertEquals(1, s.getWaitingCount(Direction.EST));
        assertEquals(0, s.getWaitingCount(Direction.SUD));
        assertEquals(0, s.getWaitingCount(Direction.OUEST));
    }

    @Test
    void ignoresMovingVehiclesAndOtherRoads() {
        FakeVehicle moving = new FakeVehicle("m", fromNorth); // pas en attente
        FakeVehicle leaving = new FakeVehicle("l", city.getRoad("nord_C_N")).waiting(50); // route qui part de C
        FakeVehicle arrived = new FakeVehicle("x", fromNorth).waiting(20);
        arrived.arrived = true;

        IntersectionSnapshot s = IntersectionSnapshot.of(center, List.of(moving, leaving, arrived));
        for (Direction d : Direction.values()) {
            assertEquals(0, s.getWaitingCount(d));
        }
    }

    @Test
    void detectsAmbulanceCloseToTheStopLine() {
        // Route de 200 m : à 175 m du départ, l'ambulance est à 25 m de la ligne
        FakeVehicle ambulance = new FakeVehicle("amb", fromEast).ambulanceAt(175);
        IntersectionSnapshot s = IntersectionSnapshot.of(center, List.of(ambulance));
        assertTrue(s.hasAmbulanceApproaching());
        assertEquals(Direction.EST, s.getAmbulanceDirection());
    }

    @Test
    void ignoresAmbulanceStuckFarFromTheStopLine() {
        // À 120 m du départ : 80 m de la ligne, trop loin pour demander le vert
        FakeVehicle ambulance = new FakeVehicle("amb", fromEast).ambulanceAt(120);
        IntersectionSnapshot s = IntersectionSnapshot.of(center, List.of(ambulance));
        assertFalse(s.hasAmbulanceApproaching());
        assertNull(s.getAmbulanceDirection());
    }

    @Test
    void keepsTheClosestAmbulance() {
        FakeVehicle far = new FakeVehicle("far", fromNorth).ambulanceAt(172);   // 28 m de la ligne
        FakeVehicle near = new FakeVehicle("near", fromSouth).ambulanceAt(190); // 10 m de la ligne
        IntersectionSnapshot s = IntersectionSnapshot.of(center, List.of(far, near));
        assertEquals(Direction.SUD, s.getAmbulanceDirection());
    }
}
