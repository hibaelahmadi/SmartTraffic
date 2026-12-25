package com.smarttraffic.model.routing;

import com.smarttraffic.model.city.Intersection;
import com.smarttraffic.model.city.Road;
import java.util.Set;

/** Recalcule un itinéraire quand une route du trajet est bloquée. */
public class Rerouter {

    private final PathFinder pathFinder;

    public Rerouter(PathFinder pathFinder) {
        this.pathFinder = pathFinder;
    }

    /**
     * @param position    prochaine intersection du véhicule
     * @param destination arrivée voulue
     * @param remaining   routes restant à parcourir après position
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