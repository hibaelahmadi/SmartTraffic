package com.smarttraffic.model.vehicle;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

class VehicleSpawnerTest {

    private static final double DT = 0.1;

    private List<Vehicle> spawn(VehicleSpawner spawner, double seconds, double dt) {
        List<Vehicle> result = new ArrayList<>();
        for (int i = 0; i < (int) (seconds / dt); i++) {
            Vehicle v = spawner.update(dt);
            if (v != null) {
                result.add(v);
            }
        }
        return result;
    }

    @Test
    void memeGraineDonneMemesVehicules() {
        VehicleSpawner a = new VehicleSpawner(new Random(42), 1.0);
        VehicleSpawner b = new VehicleSpawner(new Random(42), 1.0);

        List<String> typesA = new ArrayList<>();
        for (Vehicle v : spawn(a, 600, DT)) {
            typesA.add(v.getClass().getSimpleName());
        }
        List<String> typesB = new ArrayList<>();
        for (Vehicle v : spawn(b, 600, DT)) {
            typesB.add(v.getClass().getSimpleName());
        }

        assertFalse(typesA.isEmpty());
        assertEquals(typesA, typesB);
    }

    @Test
    void creeUnVehiculeToutesLesNSecondes() {
        VehicleSpawner spawner = new VehicleSpawner(new Random(1), 5.0);
        int count = spawn(spawner, 100, DT).size();
        assertEquals(20, count, 1); // 100 s / 5 s, à 1 près (arrondis de calcul)
    }

    @Test
    void intervallePlusCourtDonnePlusDeVehicules() {
        List<Vehicle> normal = spawn(new VehicleSpawner(new Random(1), 5.0), 100, DT);
        List<Vehicle> pointe = spawn(new VehicleSpawner(new Random(1), 2.0), 100, DT);
        assertTrue(pointe.size() > normal.size());
    }

    @Test
    void changerLIntervalleEnCoursDeRoute() {
        VehicleSpawner spawner = new VehicleSpawner(new Random(1), 10.0);
        int avant = spawn(spawner, 50, DT).size();
        spawner.setSpawnInterval(2.0);
        int apres = spawn(spawner, 50, DT).size();
        assertTrue(apres > avant);
    }

    @Test
    void melangeDeTypesCoherent() {
        VehicleSpawner spawner = new VehicleSpawner(new Random(7), 1.0);
        int cars = 0;
        int buses = 0;
        int ambulances = 0;
        for (Vehicle v : spawn(spawner, 5000, 1.0)) {
            if (v instanceof Ambulance) {
                ambulances++;
            } else if (v instanceof Bus) {
                buses++;
            } else {
                cars++;
            }
        }
        assertEquals(5000, cars + buses + ambulances);
        assertTrue(cars > buses);
        assertTrue(buses > ambulances);
        assertTrue(ambulances > 0);
    }

    @Test
    void intervalleInvalideRefuse() {
        assertThrows(IllegalArgumentException.class, () -> new VehicleSpawner(new Random(1), 0));
        VehicleSpawner spawner = new VehicleSpawner(new Random(1));
        assertThrows(IllegalArgumentException.class, () -> spawner.setSpawnInterval(-3));
    }
}