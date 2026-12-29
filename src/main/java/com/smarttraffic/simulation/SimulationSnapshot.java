package com.smarttraffic.simulation;

import com.smarttraffic.common.Direction;
import com.smarttraffic.common.IntersectionState;
import com.smarttraffic.common.LightState;
import com.smarttraffic.model.city.Intersection;
import com.smarttraffic.simulation.events.Incident;

import java.util.List;
import java.util.Map;

/**
 * Tout ce dont l'interface (P7) a besoin pour dessiner un instant de la simulation.
 *
 * @param time               heure virtuelle au format "08:42"
 * @param hour               heure virtuelle en heures décimales
 * @param speed              vitesse courante (1, 2 ou 5)
 * @param status             état du moteur
 * @param vehicles           véhicules présents
 * @param lights             couleur des feux, par intersection et par côté d'arrivée
 * @param incidents          incidents actifs (accidents, travaux, routes bloquées)
 * @param intersectionStates files d'attente par intersection (congestion par direction)
 * @param stats              KPI courants
 */
public record SimulationSnapshot(String time, double hour, int speed,
                                 SimulationEngine.Status status,
                                 List<? extends VehicleView> vehicles,
                                 Map<Intersection, Map<Direction, LightState>> lights,
                                 List<Incident> incidents,
                                 Map<Intersection, IntersectionState> intersectionStates,
                                 SimulationStats stats) {
}
