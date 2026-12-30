package com.smarttraffic.simulation;

import com.smarttraffic.common.TrafficStrategy;
import com.smarttraffic.model.city.Intersection;
import com.smarttraffic.model.city.Road;

import java.util.Set;

/** Les informations que le moteur donne au monde des véhicules (P2) à chaque tick. */
public interface WorldContext {

    /** Multiplicateur du rythme d'apparition des véhicules (1 = normal, 2 = heure de pointe). */
    double getSpawnMultiplier();

    /**
     * Stratégie de feux de cette intersection (classique ou intelligente),
     * à donner à {@code Vehicle.updateLight(...)}. Renvoie null si l'intersection n'a pas de feux.
     */
    TrafficStrategy getStrategy(Intersection intersection);

    /** Routes actuellement fermées (à donner au Rerouter). */
    Set<Road> getBlockedRoads();

    /** 1 = vitesse normale, 0 = route fermée, entre les deux = travaux. */
    double getSpeedFactor(Road road);
}
