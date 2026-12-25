package com.smarttraffic.simulation.events;

import com.smarttraffic.model.city.City;
import com.smarttraffic.model.city.Road;
import java.util.*;

/** Gère les incidents actifs de la ville. */
public class IncidentManager {

    private final City city;
    private final Random random;
    private final double probabilityPerSecond;
    private final List<Incident> incidents = new ArrayList<>();

    public IncidentManager(City city, Random random, double probabilityPerSecond) {
        this.city = city;
        this.random = random;
        this.probabilityPerSecond = probabilityPerSecond;
    }

    /** Déclenchement manuel. */
    public void add(Incident incident) {
        incidents.add(incident);
    }

    /** Appelée à chaque tick. */
    public void update(double dt) {
        for (Incident incident : incidents) {
            incident.update(dt);
        }
        incidents.removeIf(Incident::isFinished);

        if (random.nextDouble() < probabilityPerSecond * dt) {
            add(randomIncident());
        }
    }

    private Incident randomIncident() {
        List<Road> roads = new ArrayList<>(city.getRoads());
        Road road = roads.get(random.nextInt(roads.size()));
        IncidentType type = IncidentType.values()[random.nextInt(IncidentType.values().length)];
        double duration = 30 + random.nextInt(91); // 30 à 120 s
        double speedFactor = type == IncidentType.TRAVAUX ? 0.5 : 0;
        return new Incident(type, road, duration, speedFactor);
    }

    public List<Incident> getIncidents() {
        return Collections.unmodifiableList(incidents);
    }

    public Set<Road> getBlockedRoads() {
        Set<Road> blocked = new HashSet<>();
        for (Incident incident : incidents) {
            if (incident.closesRoad()) {
                blocked.add(incident.getRoad());
            }
        }
        return blocked;
    }

    /** 1 = vitesse normale, 0 = route fermée. */
    public double getSpeedFactor(Road road) {
        double factor = 1;
        for (Incident incident : incidents) {
            if (incident.getRoad() == road) {
                factor = Math.min(factor, incident.getSpeedFactor());
            }
        }
        return factor;
    }
}