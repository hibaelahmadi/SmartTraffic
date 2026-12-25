package com.smarttraffic.simulation.events;

import com.smarttraffic.model.city.Road;

/** Un incident temporaire sur une route. */
public class Incident {

    private final IncidentType type;
    private final Road road;
    private final double speedFactor; // 0 = fermée, 0.5 = moitié vitesse
    private double remainingTime;     // en secondes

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

    /** Fait avancer le temps de dt secondes. */
    public void update(double dt) {
        remainingTime = Math.max(0, remainingTime - dt);
    }

    public boolean isFinished() { return remainingTime == 0; }
    public boolean closesRoad() { return speedFactor == 0; }

    public IncidentType getType() { return type; }
    public Road getRoad() { return road; }
    public double getSpeedFactor() { return speedFactor; }
}