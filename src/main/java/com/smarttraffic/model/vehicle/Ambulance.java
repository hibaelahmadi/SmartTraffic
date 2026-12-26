package com.smarttraffic.model.vehicle;

public class Ambulance extends Vehicle {

    private boolean sirenOn = true;

    public Ambulance() {
        super(22.0, 3.0, 6.0, 5.5);
    }

    public boolean isSirenOn() {
        return sirenOn;
    }

    public void setSirenOn(boolean sirenOn) {
        this.sirenOn = sirenOn;
    }

    /** Utilisé par P5 et P3 pour déclencher la priorité aux feux. */
    public boolean isPriority() {
        return sirenOn;
    }

    @Override
    protected double computeAcceleration() {
        return followingAcceleration(); // elle respecte quand même la distance de sécurité
    }
}