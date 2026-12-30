package com.smarttraffic.model.city;

/**
 * Villes de test codées en dur, utilisables par toute l'équipe
 * en attendant le chargeur de fichiers.
 */
public final class TestCities {

    /** 50 km/h en m/s. */
    public static final double SPEED_50 = 50 / 3.6;

    private TestCities() { } // classe utilitaire : pas d'instance

    /**
     * Un carrefour simple : une intersection centrale C
     * reliée à 4 extrémités N, S, E, W par des rues à double sens.
     *
     * <pre>
     *            N (200,0)
     *            |
     * W (0,200) -C (200,200)- E (400,200)
     *            |
     *            S (200,400)
     * </pre>
     *
     * Routes créées : nord_N_C, nord_C_N, sud_S_C, sud_C_S,
     * est_E_C, est_C_E, ouest_W_C, ouest_C_W.
     */
    public static City simpleCrossroad() {
        City city = new City("Carrefour simple");

        city.addIntersection("C", 200, 200);
        city.addIntersection("N", 200, 0);
        city.addIntersection("S", 200, 400);
        city.addIntersection("E", 400, 200);
        city.addIntersection("W", 0, 200);

        city.addTwoWayRoad("nord", "N", "C", 1, SPEED_50);
        city.addTwoWayRoad("sud", "S", "C", 1, SPEED_50);
        city.addTwoWayRoad("est", "E", "C", 1, SPEED_50);
        city.addTwoWayRoad("ouest", "W", "C", 1, SPEED_50);

        return city;
    }
}