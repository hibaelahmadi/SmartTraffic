package com.smarttraffic.model.city;

import com.smarttraffic.common.Direction;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Une intersection (nœud du graphe de la ville).
 * Elle a une position (x, y) en mètres, avec l'axe Y vers le bas.
 */
public class Intersection {

    private final String id;
    private final double x;
    private final double y;
    private final List<Road> incomingRoads = new ArrayList<>();
    private final List<Road> outgoingRoads = new ArrayList<>();

    public Intersection(String id, double x, double y) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("L'id de l'intersection est obligatoire");
        }
        this.id = id;
        this.x = x;
        this.y = y;
    }

    public String getId() { return id; }
    public double getX() { return x; }
    public double getY() { return y; }

    /** Routes qui arrivent à cette intersection (lecture seule). */
    public List<Road> getIncomingRoads() {
        return Collections.unmodifiableList(incomingRoads);
    }

    /** Routes qui partent de cette intersection (lecture seule). */
    public List<Road> getOutgoingRoads() {
        return Collections.unmodifiableList(outgoingRoads);
    }

    // Appelées uniquement par City quand on ajoute une route
    void addIncomingRoad(Road road) { incomingRoads.add(road); }
    void addOutgoingRoad(Road road) { outgoingRoads.add(road); }

    /**
     * Indique de quel côté une route arrive sur cette intersection.
     * @param incoming une route dont la destination est cette intersection
     * @return la direction d'arrivée (NORD = le véhicule arrive du nord)
     */
    public Direction getDirectionOf(Road incoming) {
        if (incoming.getTo() != this) {
            throw new IllegalArgumentException(
                "La route " + incoming.getId() + " n'arrive pas à " + id);
        }
        double dx = incoming.getFrom().getX() - x;
        double dy = incoming.getFrom().getY() - y;
        if (Math.abs(dx) > Math.abs(dy)) {
            return dx > 0 ? Direction.EST : Direction.OUEST;
        }
        return dy < 0 ? Direction.NORD : Direction.SUD;
    }

    @Override
    public String toString() {
        return "Intersection " + id + " (" + x + ", " + y + ")";
    }
}