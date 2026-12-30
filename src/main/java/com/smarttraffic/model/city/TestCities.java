package com.smarttraffic.model.city;

/**
 * Villes de test codées en dur, utilisables par toute l'équipe.
 */
public final class TestCities {

    /** 50 km/h en m/s. */
    public static final double SPEED_50 = 50 / 3.6;
    /** 70 km/h en m/s (avenue principale). */
    public static final double SPEED_70 = 70 / 3.6;

    /** Distance entre deux intersections voisines de la grille, en mètres. */
    public static final double BLOCK = 300;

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

    /**
     * Une ville en grille de 3 x 3 intersections (9 intersections, 300 m entre chacune).
     * Colonnes A, B, C (de l'ouest vers l'est), lignes 1, 2, 3 (du nord vers le sud).
     *
     * <pre>
     *   A1 ---- B1 ---- C1
     *   |       |       |
     *   A2 ==== B2 ==== C2    ==== avenue principale (2 voies, 70 km/h)
     *   |       |       |
     *   A3 ---- B3 ---- C3
     * </pre>
     *
     * Toutes les rues sont à double sens. Les rues horizontales s'appellent "h",
     * les verticales "v" (exemple : h_A2_B2, v_B1_B2).
     * L'avenue principale est plus rapide : elle sert à tester le mode intelligent
     * avec un trafic déséquilibré.
     * 4 bâtiments (dont un hôpital) et 2 parkings complètent la ville.
     */
    public static City grid3x3() {
        City city = new City("Grille 3x3");

        // 9 intersections
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                city.addIntersection(name(col, row), col * BLOCK, row * BLOCK);
            }
        }

        // Rues horizontales (la ligne 2 est l'avenue principale)
        for (int row = 0; row < 3; row++) {
            boolean avenue = (row == 1);
            int lanes = avenue ? 2 : 1;
            double speed = avenue ? SPEED_70 : SPEED_50;
            for (int col = 0; col < 2; col++) {
                city.addTwoWayRoad("h", name(col, row), name(col + 1, row), lanes, speed);
            }
        }

        // Rues verticales
        for (int col = 0; col < 3; col++) {
            for (int row = 0; row < 2; row++) {
                city.addTwoWayRoad("v", name(col, row), name(col, row + 1), 1, SPEED_50);
            }
        }

        // Un bâtiment au milieu de chacun des 4 pâtés de maisons
        city.addBuilding("bat1", Building.Type.HABITATION, 50, 50, 200, 200);
        city.addBuilding("bat2", Building.Type.BUREAU, 350, 50, 200, 200);
        city.addBuilding("hopital", Building.Type.HOPITAL, 50, 350, 200, 200);
        city.addBuilding("bat4", Building.Type.COMMERCE, 350, 350, 200, 200);

        // 2 parkings le long de rues
        city.addParking("P1", "h_A1_B1", 150, 20);
        city.addParking("P2", "h_B3_C3", 150, 30);

        return city;
    }

    /** Nom d'une intersection de la grille : colonne 0 → "A", ligne 0 → "1". */
    private static String name(int col, int row) {
        return "" + (char) ('A' + col) + (row + 1);
    }
}