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

    /**
     * Crée le gestionnaire.
     *
     * @param city                 ville concernée
     * @param random               générateur à graine fixe
     * @param probabilityPerSecond probabilité d'un nouvel incident par seconde
     */
    public IncidentManager(City city, Random random, double probabilityPerSecond) {
        this.city = city;
        this.random = random;
        this.probabilityPerSecond = probabilityPerSecond;
    }

    /**
     * Déclenche un incident manuellement.
     *
     * @param incident incident à ajouter
     */
    public void add(Incident incident) {
        incidents.add(incident);
    }

    /**
     * Met à jour les incidents et peut en créer un. À appeler à chaque tick.
     *
     * @param dt temps écoulé en secondes
     */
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

    /** @return la liste non modifiable des incidents actifs */
    public List<Incident> getIncidents() {
        return Collections.unmodifiableList(incidents);
    }

    /** @return les routes actuellement fermées */
    public Set<Road> getBlockedRoads() {
        Set<Road> blocked = new HashSet<>();
        for (Incident incident : incidents) {
            if (incident.closesRoad()) {
                blocked.add(incident.getRoad());
            }
        }
        return blocked;
    }

    /**
     * @param road route à vérifier
     * @return 1 pour une vitesse normale, 0 pour une route fermée
     */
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