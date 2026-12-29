package com.smarttraffic.simulation;

import com.smarttraffic.model.city.Road;

/**
 * Ce que le moteur (P5) a besoin de lire sur un véhicule.
 * La classe Vehicle de P2 n'a qu'à écrire « implements VehicleView ».
 */
public interface VehicleView {

    /** Identifiant unique du véhicule. */
    String getId();

    /** @return true pour une ambulance */
    boolean isAmbulance();

    /** @return true si le véhicule est arrêté ou freiné (feu, file, route fermée) */
    boolean isWaiting();

    /** @return temps d'attente à la file actuelle, en secondes */
    double getWaitTime();

    /** @return la route sur laquelle se trouve le véhicule */
    Road getCurrentRoad();

    /** @return distance parcourue depuis le début de la route, en mètres (sert au dessin) */
    double getPositionOnRoad();

    /** @return true si le véhicule est arrivé à destination */
    default boolean hasArrived() {
        return false;
    }
}
