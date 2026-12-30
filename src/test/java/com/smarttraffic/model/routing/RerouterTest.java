package com.smarttraffic.model.routing;

import com.smarttraffic.model.city.City;
import com.smarttraffic.model.city.Road;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RerouterTest {

    @Test
    void gardeOuChangeLeTrajet() {
        City city = new City("test");
        city.addIntersection("A", 0, 0);
        city.addIntersection("B", 100, 0);
        city.addIntersection("C", 100, 112);
        city.addIntersection("D", 200, 0);
        Road ab = city.addRoad("AB", "A", "B", 1, 10);
        Road bd = city.addRoad("BD", "B", "D", 1, 10);
        Road ac = city.addRoad("AC", "A", "C", 1, 10);
        Road cd = city.addRoad("CD", "C", "D", 1, 10);
        Rerouter rerouter = new Rerouter(new DijkstraPathFinder());
        Route current = new Route(List.of(ab, bd));

        assertSame(current, rerouter.update(city.getIntersection("A"),
                city.getIntersection("D"), current, Set.of()));
        assertEquals(List.of(ac, cd), rerouter.update(city.getIntersection("A"),
                city.getIntersection("D"), current, Set.of(bd)).getRoads());
    }
}