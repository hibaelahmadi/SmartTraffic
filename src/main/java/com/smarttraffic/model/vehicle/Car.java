package com.smarttraffic.model.vehicle;

public class Car extends Vehicle {

    public Car() {
        super(14.0, 2.0, 4.5, 4.5); // vitesse max, accélération, freinage, longueur
    }

    @Override
    protected double computeAcceleration() {
        return followingAcceleration();
    }
}