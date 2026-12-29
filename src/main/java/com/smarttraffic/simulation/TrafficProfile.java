package com.smarttraffic.simulation;

/**
 * Profil de trafic selon l'heure : beaucoup de véhicules vers 8 h et 18 h,
 * circulation normale en milieu de journée (14 h).
 */
public final class TrafficProfile {

    private static final double PEAK_WIDTH_HOURS = 1.5;
    private static final double PEAK_EXTRA = 1.0; // +100 % au sommet : multiplicateur 2

    private TrafficProfile() { }

    /** @return 1 en circulation normale, jusqu'à 2 aux heures de pointe */
    public static double spawnMultiplier(double hour) {
        return 1 + PEAK_EXTRA * (bump(hour, 8) + bump(hour, 18));
    }

    private static double bump(double hour, double center) {
        double x = (hour - center) / PEAK_WIDTH_HOURS;
        return Math.exp(-x * x);
    }
}
