package com.smarttraffic.simulation;

import java.util.List;

/** Le monde des véhicules (module P2) tel que le moteur le voit. */
public interface TrafficWorld {

    /**
     * Fait avancer tous les véhicules (et fait apparaître les nouveaux).
     *
     * @param dt      temps écoulé en secondes
     * @param context feux, incidents et rythme du trafic fournis par le moteur
     */
    void update(double dt, WorldContext context);

    /** @return tous les véhicules présents dans la ville */
    List<? extends VehicleView> getVehicles();
}
