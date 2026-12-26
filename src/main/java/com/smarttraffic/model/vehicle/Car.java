package com.smarttraffic.model.vehicle;

/**
 * Voiture : véhicule standard de la simulation (vitesse max 14 m/s, soit environ 50 km/h).
 * Accélère librement et freine devant un leader ou un feu rouge.
 */
public class Car extends Vehicle {

    public Car() {
        super(14.0, 2.0, 4.5, 4.5); // vitesse max, accélération, freinage, longueur
    }

    @Override
    protected double computeAcceleration() {
        return followingAcceleration();
    }
}