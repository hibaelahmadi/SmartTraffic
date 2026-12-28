package com.smarttraffic.model.vehicle;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.smarttraffic.model.city.Intersection;
import com.smarttraffic.model.city.Road;
import com.smarttraffic.model.routing.PathFinder;
import com.smarttraffic.model.routing.Rerouter;
import com.smarttraffic.model.routing.Route;

class VehicleRerouteTest {

    private Road road(String id, double x1, double x2) {
        return new Road(id, new Intersection(id + "a", x1, 0), new Intersection(id + "b", x2, 0), 1, 14.0);
    }

    private Car carOn(Road... roads) {
        Car car = new Car();
        car.setRoute(new Route(List.of(roads)));
        car.setDestination(new Intersection("D", 999, 0));
        return car;
    }

    @Test
    void remplaceLeTrajetQuandUneRouteEstBloquee() {
        Road r1 = road("R1", 0, 100);
        Road r2 = road("R2", 100, 200);
        Road r3 = road("R3", 100, 300);
        Car car = carOn(r1, r2);

        PathFinder alternative = (from, to, blocked) -> new Route(List.of(r3));
        boolean changed = car.reroute(new Rerouter(alternative), Set.of(r2));

        assertTrue(changed);
        assertEquals(List.of(r1, r3), car.getRoute().getRoads());
        assertSame(r1, car.getCurrentRoad());
    }

    @Test
    void neChangeRienSiAucuneRouteNEstBloquee() {
        Road r1 = road("R1", 0, 100);
        Road r2 = road("R2", 100, 200);
        Car car = carOn(r1, r2);
        Route before = car.getRoute();

        PathFinder never = (from, to, blocked) -> new Route(List.of());
        boolean changed = car.reroute(new Rerouter(never), Set.of());

        assertFalse(changed);
        assertSame(before, car.getRoute());
    }

    @Test
    void gardeLeTrajetSiAucunChemin() {
        Road r1 = road("R1", 0, 100);
        Road r2 = road("R2", 100, 200);
        Car car = carOn(r1, r2);
        Route before = car.getRoute();

        PathFinder none = (from, to, blocked) -> null;
        boolean changed = car.reroute(new Rerouter(none), Set.of(r2));

        assertFalse(changed);
        assertSame(before, car.getRoute());
    }
}