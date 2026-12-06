package com.smarttraffic.model.city;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * La ville, représentée comme un graphe orienté :
 * les intersections sont les nœuds et les routes sont les arêtes.
 */
public class City {

    private final String name;
    private final Map<String, Intersection> intersections = new LinkedHashMap<>();
    private final Map<String, Road> roads = new LinkedHashMap<>();

    public City(String name) {
        this.name = name;
    }

    public String getName() { return name; }

    /** Ajoute une intersection. Refuse les identifiants en double. */
    public Intersection addIntersection(String id, double x, double y) {
        if (intersections.containsKey(id)) {
            throw new IllegalArgumentException("Intersection déjà existante : " + id);
        }
        Intersection intersection = new Intersection(id, x, y);
        intersections.put(id, intersection);
        return intersection;
    }

    /**
     * Ajoute une route entre deux intersections déjà présentes dans la ville.
     * La route est aussi enregistrée dans ses deux intersections.
     */
    public Road addRoad(String id, String fromId, String toId, int lanes, double maxSpeed) {
        if (roads.containsKey(id)) {
            throw new IllegalArgumentException("Route déjà existante : " + id);
        }
        Intersection from = getIntersection(fromId);
        Intersection to = getIntersection(toId);
        Road road = new Road(id, from, to, lanes, maxSpeed);
        roads.put(id, road);
        from.addOutgoingRoad(road);
        to.addIncomingRoad(road);
        return road;
    }

    /** Ajoute deux routes, une dans chaque sens (rue à double sens). */
    public void addTwoWayRoad(String id, String aId, String bId, int lanes, double maxSpeed) {
        addRoad(id + "_" + aId + "_" + bId, aId, bId, lanes, maxSpeed);
        addRoad(id + "_" + bId + "_" + aId, bId, aId, lanes, maxSpeed);
    }

    /** @throws IllegalArgumentException si l'intersection n'existe pas */
    public Intersection getIntersection(String id) {
        Intersection i = intersections.get(id);
        if (i == null) {
            throw new IllegalArgumentException("Intersection inconnue : " + id);
        }
        return i;
    }

    public Road getRoad(String id) {
        Road r = roads.get(id);
        if (r == null) {
            throw new IllegalArgumentException("Route inconnue : " + id);
        }
        return r;
    }

    public Collection<Intersection> getIntersections() {
        return Collections.unmodifiableCollection(intersections.values());
    }

    public Collection<Road> getRoads() {
        return Collections.unmodifiableCollection(roads.values());
    }

    /** Routes qui partent de cette intersection (utilisé par P6 pour Dijkstra). */
    public List<Road> getRoadsFrom(Intersection i) {
        return i.getOutgoingRoads();
    }

    /** Routes qui arrivent à cette intersection (utilisé par P5 pour IntersectionState). */
    public List<Road> getRoadsTo(Intersection i) {
        return i.getIncomingRoads();
    }

    /** Intersections atteignables directement depuis i. */
    public List<Intersection> getNeighbors(Intersection i) {
        List<Intersection> neighbors = new ArrayList<>();
        for (Road r : i.getOutgoingRoads()) {
            neighbors.add(r.getTo());
        }
        return neighbors;
    }
}