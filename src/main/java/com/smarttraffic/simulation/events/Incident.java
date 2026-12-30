package com.smarttraffic.simulation.events;

import com.smarttraffic.model.city.Road;

/** Un incident temporaire sur une route. */
public class Incident {

    private final IncidentType type;
    private final Road road;
    private final double speedFactor; // 0 = fermée, 0.5 = moitié vitesse
    private double remainingTime;     // en secondes

    /**
     * Crée un incident.
     *
     * @param type        nature de l'incident
     * @param road        route touchée
     * @param duration    durée en secondes, strictement positive
     * @param speedFactor coefficient de vitesse, de 0 (fermée) à moins de 1
     * @throws IllegalArgumentException si une valeur est invalide
     */
    public Incident(IncidentType type, Road road, double duration, double speedFactor) {
        if (type == null || road == null) {
            throw new IllegalArgumentException("Type et route obligatoires");
        }
        if (duration <= 0 || speedFactor < 0 || speedFactor >= 1) {
            throw new IllegalArgumentException("Durée ou coefficient invalide");
        }
        this.type = type;
        this.road = road;
        this.remainingTime = duration;
        this.speedFactor = speedFactor;
    }

    /**
     * Fait avancer le temps.
     *
     * @param dt temps écoulé en secondes
     */
    public void update(double dt) {
        remainingTime = Math.max(0, remainingTime - dt);
    }

    /** @return true si la durée est écoulée */
    public boolean isFinished() { return remainingTime == 0; }

    /** @return true si l'incident ferme la route */
    public boolean closesRoad() { return speedFactor == 0; }

    /** @return le type d'incident */
    public IncidentType getType() { return type; }

    /** @return la route touchée */
    public Road getRoad() { return road; }

    /** @return le coefficient de vitesse */
    public double getSpeedFactor() { return speedFactor; }
}