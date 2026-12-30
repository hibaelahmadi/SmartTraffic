package com.smarttraffic.model.routing;

import com.smarttraffic.model.city.City;
import com.smarttraffic.model.city.Road;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DijkstraPathFinderTest {

    private final PathFinder finder = new DijkstraPathFinder();
    private City city;
    private Road ab, bd, ac, cd;

    @BeforeEach
    void setUp() {
        city = new City("test");
        city.addIntersection("A", 0, 0);
        city.addIntersection("B", 100, 0);
        city.addIntersection("C", 100, 112);
        city.addIntersection("D", 200, 0);
        ab = city.addRoad("AB", "A", "B", 1, 10);
        bd = city.addRoad("BD", "B", "D", 1, 10);
        ac = city.addRoad("AC", "A", "C", 1, 10);
        cd = city.addRoad("CD", "C", "D", 1, 10);
    }

    private Route find(String from, String to, Set<Road> blocked) {
        return finder.findRoute(city.getIntersection(from),
                city.getIntersection(to), blocked);
    }

    @Test
    void choisitLeCheminLePlusRapide() {
        Route route = find("A", "D", Set.of());
        assertEquals(List.of(ab, bd), route.getRoads());
        assertEquals(20.0, route.getTravelTime(), 0.001);
    }

    @Test
    void contourneUneRouteBloquee() {
        Route route = find("A", "D", Set.of(bd));
        assertEquals(List.of(ac, cd), route.getRoads());
    }

    @Test
    void retourneNullSansChemin() {
        assertNull(find("A", "D", Set.of(bd, cd)));
    }

    @Test
    void departEgalArrivee() {
        assertTrue(find("A", "A", Set.of()).getRoads().isEmpty());
    }
}