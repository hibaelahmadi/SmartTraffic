package com.smarttraffic.model.routing;

import com.smarttraffic.model.city.Intersection;
import com.smarttraffic.model.city.Road;
import java.util.*;

/** Recherche du chemin le plus rapide avec l'algorithme de Dijkstra. */
public class DijkstraPathFinder implements PathFinder {

    /** Une intersection à explorer et le temps pour l'atteindre. */
    private record Step(Intersection node, double time) { }

    @Override
    public Route findRoute(Intersection from, Intersection to, Set<Road> blockedRoads) {
        Map<Intersection, Double> bestTime = new HashMap<>();
        Map<Intersection, Road> previousRoad = new HashMap<>();
        PriorityQueue<Step> queue =
                new PriorityQueue<>(Comparator.comparingDouble(Step::time));

        bestTime.put(from, 0.0);
        queue.add(new Step(from, 0.0));

        while (!queue.isEmpty()) {
            Step current = queue.poll(); // la plus proche

            if (current.node() == to) {
                return buildRoute(from, to, previousRoad);
            }
            if (current.time() > bestTime.get(current.node())) {
                continue; // ancienne valeur, déjà améliorée
            }

            for (Road road : current.node().getOutgoingRoads()) {
                if (blockedRoads.contains(road)) {
                    continue;
                }
                double time = current.time() + road.getLength() / road.getMaxSpeed();
                Intersection next = road.getTo();

                if (time < bestTime.getOrDefault(next, Double.MAX_VALUE)) {
                    bestTime.put(next, time);
                    previousRoad.put(next, road);
                    queue.add(new Step(next, time));
                }
            }
        }
        return null; // aucun chemin
    }

    /** Remonte de l'arrivée vers le départ, puis inverse la liste. */
    private Route buildRoute(Intersection from, Intersection to,
                             Map<Intersection, Road> previousRoad) {
        List<Road> roads = new ArrayList<>();
        Intersection node = to;
        while (node != from) {
            Road road = previousRoad.get(node);
            roads.add(road);
            node = road.getFrom();
        }
        Collections.reverse(roads);
        return new Route(roads);
    }
}