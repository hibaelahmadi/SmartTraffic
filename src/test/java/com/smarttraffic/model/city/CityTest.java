package com.smarttraffic.model.city;

import com.smarttraffic.common.Direction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CityTest {

    private City city;
    private Intersection center;

    @BeforeEach
    void setUp() {
        city = TestCities.simpleCrossroad();
        center = city.getIntersection("C");
    }

    @Test
    void carrefourContient5IntersectionsEt8Routes() {
        assertEquals(5, city.getIntersections().size());
        assertEquals(8, city.getRoads().size());
    }

    @Test
    void leCentreA4RoutesEntrantesEt4Sortantes() {
        assertEquals(4, city.getRoadsTo(center).size());
        assertEquals(4, city.getRoadsFrom(center).size());
        assertEquals(4, city.getNeighbors(center).size());
    }

    @Test
    void lesRoutesMesurent200Metres() {
        assertEquals(200.0, city.getRoad("nord_N_C").getLength(), 0.001);
    }

    @Test
    void directionsDArriveeCorrectes() {
        assertEquals(Direction.NORD,  center.getDirectionOf(city.getRoad("nord_N_C")));
        assertEquals(Direction.SUD,   center.getDirectionOf(city.getRoad("sud_S_C")));
        assertEquals(Direction.EST,   center.getDirectionOf(city.getRoad("est_E_C")));
        assertEquals(Direction.OUEST, center.getDirectionOf(city.getRoad("ouest_W_C")));
    }

    @Test
    void getDirectionOfRefuseUneRouteQuiNArrivePasIci() {
        Road sortante = city.getRoad("nord_C_N"); // part du centre, n'y arrive pas
        assertThrows(IllegalArgumentException.class, () -> center.getDirectionOf(sortante));
    }

    @Test
    void intersectionEnDoubleRefusee() {
        assertThrows(IllegalArgumentException.class, () -> city.addIntersection("C", 0, 0));
    }

    @Test
    void routeVersIntersectionInconnueRefusee() {
        assertThrows(IllegalArgumentException.class,
                () -> city.addRoad("r", "C", "INCONNUE", 1, 10));
    }

    @Test
    void routeAvecValeursInvalidesRefusee() {
        assertThrows(IllegalArgumentException.class,
                () -> city.addRoad("r1", "C", "C", 1, 10));   // boucle
        assertThrows(IllegalArgumentException.class,
                () -> city.addRoad("r2", "C", "N", 0, 10));   // 0 voie
        assertThrows(IllegalArgumentException.class,
                () -> city.addRoad("r3", "C", "N", 1, -5));   // vitesse négative
    }
}