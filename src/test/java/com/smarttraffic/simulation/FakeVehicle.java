package com.smarttraffic.simulation;

import com.smarttraffic.model.city.Road;

/** Véhicule factice pour les tests : tous les champs sont réglables. */
class FakeVehicle implements VehicleView {
    final String id;
    Road road;
    double position;
    double waitTime;
    boolean waiting;
    boolean ambulance;
    boolean arrived;

    FakeVehicle(String id, Road road) {
        this.id = id;
        this.road = road;
    }

    FakeVehicle waiting(double waitTime) {
        this.waiting = true;
        this.waitTime = waitTime;
        return this;
    }

    FakeVehicle ambulanceAt(double position) {
        this.ambulance = true;
        this.position = position;
        return this;
    }

    @Override public String getId() { return id; }
    @Override public boolean isAmbulance() { return ambulance; }
    @Override public boolean isWaiting() { return waiting; }
    @Override public double getWaitTime() { return waitTime; }
    @Override public Road getCurrentRoad() { return road; }
    @Override public double getPositionOnRoad() { return position; }
    @Override public boolean hasArrived() { return arrived; }
}
