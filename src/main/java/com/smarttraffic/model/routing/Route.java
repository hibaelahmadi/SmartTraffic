package com.smarttraffic.model.routing;

import com.smarttraffic.model.city.Road;
import java.util.List;

/** Un itinéraire : les routes à suivre, dans l'ordre. */
public class Route {

    private final List<Road> roads;

    public Route(List<Road> roads) {
        this.roads = List.copyOf(roads); // copie non modifiable
    }

    public List<Road> getRoads() {
        return roads;
    }

    /** Durée du trajet en secondes, à la vitesse maximale. */
    public double getTravelTime() {
        double total = 0;
        for (Road road : roads) {
            total += road.getLength() / road.getMaxSpeed();
        }
        return total;
    }
}