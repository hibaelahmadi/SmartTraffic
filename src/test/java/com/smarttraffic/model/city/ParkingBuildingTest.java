package com.smarttraffic.model.city;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ParkingBuildingTest {

    private City city;

    @BeforeEach
    void setUp() {
        city = TestCities.grid3x3();
    }

    // ---------- Grille 3x3 ----------

    @Test
    void grilleContient9Intersections24Routes4Batiments2Parkings() {
        assertEquals(9, city.getIntersections().size());
        assertEquals(24, city.getRoads().size());
        assertEquals(4, city.getBuildings().size());
        assertEquals(2, city.getParkings().size());
    }

    @Test
    void leCentreDeLaGrilleA4Directions() {
        Intersection b2 = city.getIntersection("B2");
        assertEquals(4, city.getRoadsTo(b2).size());
        assertEquals(com.smarttraffic.common.Direction.OUEST,
                b2.getDirectionOf(city.getRoad("h_A2_B2")));
        assertEquals(com.smarttraffic.common.Direction.NORD,
                b2.getDirectionOf(city.getRoad("v_B1_B2")));
    }

    @Test
    void lAvenuePrincipaleEstPlusRapideEtA2Voies() {
        Road avenue = city.getRoad("h_A2_B2");
        assertEquals(2, avenue.getLanes());
        assertEquals(TestCities.SPEED_70, avenue.getMaxSpeed(), 0.001);
        assertEquals(300.0, avenue.getLength(), 0.001);
    }

    // ---------- Parking ----------

    @Test
    void onPeutSeGarerEtRessortir() {
        Parking p = city.getParking("P1");
        assertEquals(20, p.getFreeSpaces());
        p.park();
        p.park();
        assertEquals(2, p.getOccupied());
        p.leave();
        assertEquals(19, p.getFreeSpaces());
    }

    @Test
    void parkingPleinRefuseUnVehicule() {
        Parking petit = city.addParking("petit", "v_A1_A2", 10, 1);
        petit.park();
        assertTrue(petit.isFull());
        assertThrows(IllegalStateException.class, petit::park);
    }

    @Test
    void sortirDUnParkingVideEstRefuse() {
        assertThrows(IllegalStateException.class, () -> city.getParking("P2").leave());
    }

    @Test
    void parkingHorsDeLaRouteRefuse() {
        // la route mesure 300 m : une position de 500 m est impossible
        assertThrows(IllegalArgumentException.class,
                () -> city.addParking("loin", "h_A1_B1", 500, 10));
    }

    @Test
    void parkingSurRouteInconnueRefuse() {
        assertThrows(IllegalArgumentException.class,
                () -> city.addParking("x", "route_inexistante", 10, 10));
    }

    @Test
    void getParkingsOnRetrouveLeParkingDUneRoute() {
        assertEquals(1, city.getParkingsOn(city.getRoad("h_A1_B1")).size());
        assertEquals(0, city.getParkingsOn(city.getRoad("v_A1_A2")).size());
    }

    // ---------- Building ----------

    @Test
    void laGrilleContientUnHopital() {
        long hopitaux = city.getBuildings().stream()
                .filter(b -> b.getType() == Building.Type.HOPITAL)
                .count();
        assertEquals(1, hopitaux);
    }

    @Test
    void batimentAvecDimensionsInvalidesRefuse() {
        assertThrows(IllegalArgumentException.class,
                () -> city.addBuilding("b", Building.Type.BUREAU, 0, 0, 0, 10));
    }

    @Test
    void batimentEnDoubleRefuse() {
        assertThrows(IllegalArgumentException.class,
                () -> city.addBuilding("hopital", Building.Type.HOPITAL, 0, 0, 10, 10));
    }
}