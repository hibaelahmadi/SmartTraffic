package com.smarttraffic.simulation;

/** Collecte des statistiques (implémentée par P5, lue par P7). */
public interface StatsCollector {
    void onVehicleSpawned(VehicleView v, double time);
    void onVehicleWaiting(VehicleView v, double dt);
    void onVehicleArrived(VehicleView v, double time);
    SimulationStats getSnapshot(); // KPI courants
}
