package com.smarttraffic.common;

/**
 * Photographie d'une intersection à un instant donné.
 * Construite par P5 (moteur), lue par P3 (feux classiques) et P4 (feux intelligents).
 */
public interface IntersectionState {
    int getWaitingCount(Direction d);       // véhicules en attente
    double getTotalWaitTime(Direction d);   // temps d'attente cumulé (s)
    double getMaxWaitTime(Direction d);     // plus long temps d'attente (s)
    boolean hasAmbulanceApproaching();
    Direction getAmbulanceDirection();      // null s'il n'y en a pas
}
