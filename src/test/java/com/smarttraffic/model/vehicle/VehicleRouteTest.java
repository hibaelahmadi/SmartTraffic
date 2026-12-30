package com.smarttraffic.model.vehicle;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.smarttraffic.model.city.Intersection;
import com.smarttraffic.model.city.Road;
import com.smarttraffic.model.routing.Route;

class VehicleRouteTest {

    private static final double DT = 0.1;

    private void run(Vehicle v, double seconds) {
        for (int i = 0; i < (int) (seconds / DT); i++) {
            v.update(DT);
        }
    }

    private Road road(String id, double x1, double x2, double maxSpeed) {
        return new Road(id, new Intersection(id + "a", x1, 0), new Intersection(id + "b", x2, 0), 1, maxSpeed);
    }

    @Test
    void respecteLaVitesseMaxDeLaRoute() {
        Road r = road("R1", 0, 1000, 5.0);
        Car car = new Car();
        car.setRoute(new Route(List.of(r)));
        run(car, 10);
        assertEquals(5.0, car.getSpeed(), 1e-9);
    }

    @Test
    void facteurDeVitesseRalentit() {
        Car car = new Car();
        car.setSpeedFactor(0.5);
        run(car, 20);
        assertEquals(7.0, car.getSpeed(), 1e-9); // 14 * 0,5
    }

    @Test
    void routeFermeeImmobilise() {
        Car car = new Car();
        car.setSpeedFactor(0.0);
        run(car, 5);
        assertEquals(0.0, car.getSpeed(), 1e-9);
    }

    @Test
    void passeALaRouteSuivanteEtArrive() {
        Road r1 = road("R1", 0, 100, 20.0);
        Road r2 = road("R2", 100, 200, 20.0);
        Car car = new Car();
        car.setRoute(new Route(List.of(r1, r2)));
        assertSame(r1, car.getCurrentRoad());

        for (int i = 0; i < 600 && car.getCurrentRoad() == r1; i++) {
            car.update(DT);
        }
        assertSame(r2, car.getCurrentRoad());

        for (int i = 0; i < 1200 && !car.hasArrived(); i++) {
            car.update(DT);
        }
        assertTrue(car.hasArrived());
        assertNull(car.getCurrentRoad());
    }
}