package com.smarttraffic.simulation;

import com.smarttraffic.model.city.Road;
import com.smarttraffic.model.vehicle.Ambulance;
import com.smarttraffic.model.vehicle.Vehicle;

/**
 * Enveloppe autour d'un véhicule de P2 : lui ajoute l'identifiant dont le moteur a besoin
 * pour les statistiques, et l'expose sous la forme {@link VehicleView}.
 * P7 peut appeler {@link #getVehicle()} pour savoir quoi dessiner (Car, Bus ou Ambulance).
 */
public final class TrackedVehicle implements VehicleView {

    private final String id;
    private final Vehicle vehicle;

    public TrackedVehicle(String id, Vehicle vehicle) {
        this.id = id;
        this.vehicle = vehicle;
    }

    public Vehicle getVehicle() { return vehicle; }

    @Override public String getId() { return id; }

    /** Une ambulance dont la sirène est allumée (c'est elle qui demande le vert). */
    @Override public boolean isAmbulance() {
        return vehicle instanceof Ambulance a && a.isPriority();
    }

    @Override public boolean isWaiting() { return vehicle.isWaiting(); }
    @Override public double getWaitTime() { return vehicle.getWaitTime(); }
    @Override public Road getCurrentRoad() { return vehicle.getCurrentRoad(); }
    @Override public double getPositionOnRoad() { return vehicle.getPosition(); }
    @Override public boolean hasArrived() { return vehicle.hasArrived(); }
}
