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
 * Elle contient aussi les bâtiments et les parkings.
 */
public class City {

    private final String name;
    private final Map<String, Intersection> intersections = new LinkedHashMap<>();
    private final Map<String, Road> roads = new LinkedHashMap<>();
    private final Map<String, Building> buildings = new LinkedHashMap<>();
    private final Map<String, Parking> parkings = new LinkedHashMap<>();

    public City(String name) {
        this.name = name;
    }

    public String getName() { return name; }

    // ---------- Intersections ----------

    /** Ajoute une intersection. Refuse les identifiants en double. */
    public Intersection addIntersection(String id, double x, double y) {
        if (intersections.containsKey(id)) {
            throw new IllegalArgumentException("Intersection déjà existante : " + id);
        }
        Intersection intersection = new Intersection(id, x, y);
        intersections.put(id, intersection);
        return intersection;
    }

    /** @throws IllegalArgumentException si l'intersection n'existe pas */
    public Intersection getIntersection(String id) {
        Intersection i = intersections.get(id);
        if (i == null) {
            throw new IllegalArgumentException("Intersection inconnue : " + id);
        }
        return i;
    }

    public Collection<Intersection> getIntersections() {
        return Collections.unmodifiableCollection(intersections.values());
    }

    // ---------- Routes ----------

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

    /** @throws IllegalArgumentException si la route n'existe pas */
    public Road getRoad(String id) {
        Road r = roads.get(id);
        if (r == null) {
            throw new IllegalArgumentException("Route inconnue : " + id);
        }
        return r;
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

    // ---------- Bâtiments ----------

    /** Ajoute un bâtiment. Refuse les identifiants en double. */
    public Building addBuilding(String id, Building.Type type,
                                double x, double y, double width, double height) {
        if (buildings.containsKey(id)) {
            throw new IllegalArgumentException("Bâtiment déjà existant : " + id);
        }
        Building building = new Building(id, type, x, y, width, height);
        buildings.put(id, building);
        return building;
    }

    public Collection<Building> getBuildings() {
        return Collections.unmodifiableCollection(buildings.values());
    }

    // ---------- Parkings ----------

    /**
     * Ajoute un parking le long d'une route déjà présente dans la ville.
     * @param position distance en mètres depuis le début de la route
     */
    public Parking addParking(String id, String roadId, double position, int capacity) {
        if (parkings.containsKey(id)) {
            throw new IllegalArgumentException("Parking déjà existant : " + id);
        }
        Parking parking = new Parking(id, getRoad(roadId), position, capacity);
        parkings.put(id, parking);
        return parking;
    }

    /** @throws IllegalArgumentException si le parking n'existe pas */
    public Parking getParking(String id) {
        Parking p = parkings.get(id);
        if (p == null) {
            throw new IllegalArgumentException("Parking inconnu : " + id);
        }
        return p;
    }

    public Collection<Parking> getParkings() {
        return Collections.unmodifiableCollection(parkings.values());
    }

    /** Parkings situés sur une route donnée (utile à P6 pour le stationnement). */
    public List<Parking> getParkingsOn(Road road) {
        List<Parking> result = new ArrayList<>();
        for (Parking p : parkings.values()) {
            if (p.getRoad() == road) {
                result.add(p);
            }
        }
        return result;
    }
}