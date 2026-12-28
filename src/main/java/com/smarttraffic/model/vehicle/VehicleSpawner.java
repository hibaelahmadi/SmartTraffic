package com.smarttraffic.model.vehicle;

import java.util.Random;

/**
 * Fait apparaître des véhicules à intervalles réguliers.
 * Toute l'aléatoire passe par le Random fourni (graine fixe) pour que deux
 * simulations avec la même graine produisent exactement les mêmes véhicules.
 */
public class VehicleSpawner {

    private static final double AMBULANCE_PROBABILITY = 0.02;
    private static final double BUS_PROBABILITY = 0.08;

    private final Random random;
    private double spawnInterval; // secondes entre deux véhicules
    private double timer;

    public VehicleSpawner(Random random, double spawnInterval) {
        if (random == null) {
            throw new IllegalArgumentException("Le Random est obligatoire");
        }
        checkInterval(spawnInterval);
        this.random = random;
        this.spawnInterval = spawnInterval;
    }

    public VehicleSpawner(Random random) {
        this(random, 5.0);
    }

    /** Réglé par le moteur : petit intervalle aux heures de pointe, grand en heures creuses. */
    public void setSpawnInterval(double seconds) {
        checkInterval(seconds);
        this.spawnInterval = seconds;
    }

    public double getSpawnInterval() {
        return spawnInterval;
    }

    /**
     * À appeler à chaque tick.
     * @return un nouveau véhicule, ou null s'il n'est pas encore temps d'en créer un
     */
    public Vehicle update(double dt) {
        timer += dt;
        if (timer < spawnInterval) {
            return null;
        }
        timer -= spawnInterval;
        return createVehicle();
    }

    private Vehicle createVehicle() {
        double r = random.nextDouble(); // un seul tirage par véhicule
        if (r < AMBULANCE_PROBABILITY) {
            return new Ambulance();
        }
        if (r < AMBULANCE_PROBABILITY + BUS_PROBABILITY) {
            return new Bus();
        }
        return new Car();
    }

    private static void checkInterval(double seconds) {
        if (seconds <= 0) {
            throw new IllegalArgumentException("L'intervalle doit être positif : " + seconds);
        }
    }
}