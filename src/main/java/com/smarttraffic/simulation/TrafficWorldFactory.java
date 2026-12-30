package com.smarttraffic.simulation;

/** Crée un monde de véhicules neuf : utilisé au démarrage et à chaque réinitialisation. */
@FunctionalInterface
public interface TrafficWorldFactory {
    TrafficWorld create(SimulationConfig config);
}
