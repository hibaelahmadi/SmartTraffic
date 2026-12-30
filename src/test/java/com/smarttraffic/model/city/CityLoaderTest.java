package com.smarttraffic.model.city;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CityLoaderTest {

    // ---------- Chargement des vrais fichiers de carte ----------

    @Test
    void chargeLaGrilleDepuisLesRessources() throws InvalidMapException {
        City city = CityLoader.loadResource("/maps/grille3x3.txt");
        City reference = TestCities.grid3x3();

        assertEquals("Grille 3x3", city.getName());
        assertEquals(reference.getIntersections().size(), city.getIntersections().size());
        assertEquals(reference.getRoads().size(), city.getRoads().size());
        assertEquals(reference.getBuildings().size(), city.getBuildings().size());
        assertEquals(reference.getParkings().size(), city.getParkings().size());
        // la vitesse est écrite en km/h dans le fichier et convertie en m/s
        assertEquals(TestCities.SPEED_70, city.getRoad("h_A2_B2").getMaxSpeed(), 0.001);
    }

    @Test
    void chargeLeCarrefourDepuisLesRessources() throws InvalidMapException {
        City city = CityLoader.loadResource("/maps/carrefour.txt");
        assertEquals(5, city.getIntersections().size());
        assertEquals(8, city.getRoads().size());
        assertEquals(200.0, city.getRoad("nord_N_C").getLength(), 0.001);
    }

    @Test
    void ressourceIntrouvable() {
        assertThrows(InvalidMapException.class,
                () -> CityLoader.loadResource("/maps/nexiste_pas.txt"));
    }

    // ---------- Fichiers valides écrits directement dans le test ----------

    @Test
    void ignoreLesCommentairesEtLesLignesVides() throws InvalidMapException {
        City city = CityLoader.parse(List.of(
                "# un commentaire",
                "",
                "CITY Mini ville",
                "INTERSECTION A 0 0",
                "   ",
                "INTERSECTION B 100 0",
                "ROAD r A B 1 50"));
        assertEquals("Mini ville", city.getName());
        assertEquals(2, city.getIntersections().size());
        assertEquals(1, city.getRoads().size()); // ROAD = sens unique
    }

    // ---------- Fichiers invalides : on vérifie le numéro de ligne ----------

    /** Vérifie que le chargement échoue et que l'erreur est signalée à la bonne ligne. */
    private void assertErreurALigne(int ligneAttendue, String... lignes) {
        InvalidMapException e = assertThrows(InvalidMapException.class,
                () -> CityLoader.parse(List.of(lignes)));
        assertEquals(ligneAttendue, e.getLineNumber(), "message reçu : " + e.getMessage());
    }

    @Test
    void fichierSansCity() {
        assertErreurALigne(1, "INTERSECTION A 0 0");
    }

    @Test
    void cityEnDouble() {
        assertErreurALigne(2, "CITY X", "CITY Y");
    }

    @Test
    void instructionInconnue() {
        assertErreurALigne(2, "CITY X", "MAISON A 0 0");
    }

    @Test
    void mauvaisNombreDArguments() {
        assertErreurALigne(2, "CITY X", "INTERSECTION A 0");
    }

    @Test
    void nombreInvalide() {
        assertErreurALigne(2, "CITY X", "INTERSECTION A abc 0");
    }

    @Test
    void intersectionEnDouble() {
        assertErreurALigne(3, "CITY X", "INTERSECTION A 0 0", "INTERSECTION A 5 5");
    }

    @Test
    void routeVersIntersectionInconnue() {
        assertErreurALigne(3, "CITY X", "INTERSECTION A 0 0", "ROAD r A Z 1 50");
    }

    @Test
    void routeAvecVitesseNegative() {
        assertErreurALigne(4, "CITY X", "INTERSECTION A 0 0", "INTERSECTION B 9 0",
                "ROAD r A B 1 -50");
    }

    @Test
    void typeDeBatimentInconnu() {
        assertErreurALigne(2, "CITY X", "BUILDING b CHATEAU 0 0 10 10");
    }

    @Test
    void fichierSansIntersection() {
        assertThrows(InvalidMapException.class, () -> CityLoader.parse(List.of("CITY Vide")));
        assertThrows(InvalidMapException.class, () -> CityLoader.parse(List.of()));
    }
}