package com.smarttraffic.model.vehicle;

public class Bus extends Vehicle {
	/**
	 * Bus : plus lent et plus long qu'une voiture, avec des passagers (capacité 60).
	 * Peut s'arrêter à un arrêt pendant une durée donnée avant de repartir.
	 */

    private final int capacity = 60;
    private int passengers;
    private double stopTimeRemaining; // secondes d'arrêt restantes à un arrêt de bus

    public Bus() {
        super(10.0, 1.2, 3.5, 12.0); // vitesse max, accélération, freinage, longueur
    }

    /** Demande au bus de s'arrêter pendant 'seconds' secondes à un arrêt. */
    public void startBusStop(double seconds) {
        this.stopTimeRemaining = seconds;
    }

    public boolean isAtStop() {
        return stopTimeRemaining > 0;
    }

    public void boardPassengers(int n) {
        passengers = Math.min(capacity, passengers + n);
    }

    public void alightPassengers(int n) {
        passengers = Math.max(0, passengers - n);
    }

    public int getPassengers() {
        return passengers;
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        // le temps d'arrêt ne s'écoule que lorsque le bus est à l'arrêt complet
        if (stopTimeRemaining > 0 && speed < 0.1) {
            stopTimeRemaining = Math.max(0, stopTimeRemaining - dt);
        }
    }

    @Override
    protected double computeAcceleration() {
        if (stopTimeRemaining > 0) {
            return -maxBrake;
        }
        return followingAcceleration();
    }
}