package com.smarttraffic.simulation;

/**
 * KPI à un instant donné (photographie immuable).
 *
 * @param timeSeconds         temps de simulation écoulé
 * @param spawned             véhicules apparus depuis le début
 * @param arrived             véhicules arrivés à destination
 * @param active              véhicules encore en route
 * @param avgWaitSeconds      temps d'attente moyen par véhicule apparu
 * @param maxWaitSeconds      plus long temps d'attente total d'un véhicule
 * @param maxQueueLength      plus grande file d'attente observée sur une route
 * @param throughputPerMinute véhicules arrivés par minute
 * @param avgAmbulanceWait    temps d'attente moyen des ambulances
 */
public record SimulationStats(double timeSeconds, int spawned, int arrived, int active,
                              double avgWaitSeconds, double maxWaitSeconds, int maxQueueLength,
                              double throughputPerMinute, double avgAmbulanceWait) {
}
