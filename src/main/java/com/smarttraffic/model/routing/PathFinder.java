package com.smarttraffic.model.routing;

import com.smarttraffic.model.city.Intersection;
import com.smarttraffic.model.city.Road;
import java.util.Set;

public interface PathFinder {

    /**
     * @return le chemin le plus rapide, ou null si aucun chemin n'existe
     */
    Route findRoute(Intersection from, Intersection to, Set<Road> blockedRoads);
}