package com.smarttraffic.model.routing;

import com.smarttraffic.model.city.Intersection;
import com.smarttraffic.model.city.Road;
import java.util.Set;

/** Contrat de recherche d'itinéraire entre deux intersections. */
public interface PathFinder {

    /**
     * Cherche le chemin le plus rapide.
     *
     * @param from         intersection de départ
     * @param to           intersection d'arrivée
     * @param blockedRoads routes à éviter (ensemble vide si aucune)
     * @return l'itinéraire, ou null si aucun chemin n'existe
     */
    Route findRoute(Intersection from, Intersection to, Set<Road> blockedRoads);
}