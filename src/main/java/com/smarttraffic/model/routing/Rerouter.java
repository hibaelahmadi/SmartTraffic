package com.smarttraffic.model.routing;

import com.smarttraffic.model.city.Intersection;
import com.smarttraffic.model.city.Road;
import java.util.Set;

/** Recalcule un itinéraire quand une route du trajet est bloquée. */
public class Rerouter {

    private final PathFinder pathFinder;

    /**
     * @param pathFinder algorithme de recherche de chemin
     */
    public Rerouter(PathFinder pathFinder) {
        this.pathFinder = pathFinder;
    }

    /**
     * Vérifie le trajet et le recalcule si nécessaire.
     *
     * @param position     prochaine intersection du véhicule
     * @param destination  arrivée voulue
     * @param remaining    routes restant à parcourir après position
     * @param blockedRoads routes fermées
     * @return le trajet actuel ou un nouveau, ou null s'il faut attendre
     */
    public Route update(Intersection position, Intersection destination,
                        Route remaining, Set<Road> blockedRoads) {
        boolean blocked = remaining.getRoads().stream()
                .anyMatch(blockedRoads::contains);
        if (!blocked) {
            return remaining;
        }
        return pathFinder.findRoute(position, destination, blockedRoads);
    }
}