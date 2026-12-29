package com.smarttraffic.model.vehicle;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class BusAmbulanceTest {

    private static final double DT = 0.1;

    private void run(Vehicle v, double seconds) {
        for (int i = 0; i < (int) (seconds / DT); i++) {
            v.update(DT);
        }
    }

    @Test
    void busPlusLentQueVoiture() {
        Bus bus = new Bus();
        Car car = new Car();
        run(bus, 30);
        run(car, 30);
        assertTrue(bus.getSpeed() < car.getSpeed());
        assertTrue(bus.getLength() > car.getLength());
    }

    @Test
    void ambulancePlusRapideQueVoiture() {
        Ambulance amb = new Ambulance();
        Car car = new Car();
        run(amb, 30);
        run(car, 30);
        assertTrue(amb.getSpeed() > car.getSpeed());
        assertTrue(amb.isPriority());
    }

    @Test
    void busSArreteALArretPuisRepart() {
        Bus bus = new Bus();
        run(bus, 5);
        bus.startBusStop(2);
        run(bus, 3);
        assertEquals(0.0, bus.getSpeed(), 1e-9);
        assertTrue(bus.isAtStop());

        run(bus, 10);
        assertFalse(bus.isAtStop());
        assertTrue(bus.getSpeed() > 0);
    }

    @Test
    void passagersLimitesParCapacite() {
        Bus bus = new Bus();
        bus.boardPassengers(100);
        assertEquals(60, bus.getPassengers());
        bus.alightPassengers(20);
        assertEquals(40, bus.getPassengers());
    }
}