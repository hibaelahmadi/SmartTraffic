package com.smarttraffic.simulation;

import com.smarttraffic.model.city.City;
import com.smarttraffic.model.city.Road;
import com.smarttraffic.model.city.TestCities;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DefaultStatsCollectorTest {

    private Road road;
    private DefaultStatsCollector stats;

    @BeforeEach
    void setUp() {
        City city = TestCities.simpleCrossroad();
        road = city.getRoad("nord_N_C");
        stats = new DefaultStatsCollector(10);
    }

    @Test
    void emptyCollectorGivesZeros() {
        SimulationStats s = stats.getSnapshot();
        assertEquals(0, s.spawned());
        assertEquals(0.0, s.avgWaitSeconds(), 1e-9);
        assertEquals(0.0, s.throughputPerMinute(), 1e-9);
        assertEquals(0.0, s.avgAmbulanceWait(), 1e-9);
    }

    @Test
    void computesAverageAndMaximumWait() {
        FakeVehicle a = new FakeVehicle("a", road);
        FakeVehicle b = new FakeVehicle("b", road);
        stats.onVehicleSpawned(a, 0);
        stats.onVehicleSpawned(b, 0);
        stats.onVehicleWaiting(a, 10);
        stats.onVehicleWaiting(b, 12);
        stats.onVehicleWaiting(b, 8);

        SimulationStats s = stats.getSnapshot();
        assertEquals(2, s.spawned());
        assertEquals(15.0, s.avgWaitSeconds(), 1e-9); // (10 + 20) / 2
        assertEquals(20.0, s.maxWaitSeconds(), 1e-9);
    }

    @Test
    void countsEachVehicleOnlyOnce() {
        FakeVehicle a = new FakeVehicle("a", road);
        stats.onVehicleSpawned(a, 0);
        stats.onVehicleSpawned(a, 1);
        assertEquals(1, stats.getSnapshot().spawned());
    }

    @Test
    void computesThroughputPerMinute() {
        for (int i = 0; i < 6; i++) {
            FakeVehicle v = new FakeVehicle("v" + i, road);
            stats.onVehicleSpawned(v, 0);
            stats.onVehicleArrived(v, 30);
        }
        stats.onTick(120, 0); // deux minutes écoulées
        SimulationStats s = stats.getSnapshot();
        assertEquals(6, s.arrived());
        assertEquals(0, s.active());
        assertEquals(3.0, s.throughputPerMinute(), 1e-9);
    }

    @Test
    void averagesAmbulanceWaitOverAmbulancesOnly() {
        FakeVehicle car = new FakeVehicle("car", road);
        FakeVehicle amb = new FakeVehicle("amb", road).ambulanceAt(0);
        stats.onVehicleSpawned(car, 0);
        stats.onVehicleSpawned(amb, 0);
        stats.onVehicleWaiting(car, 40);
        stats.onVehicleWaiting(amb, 6);
        assertEquals(6.0, stats.getSnapshot().avgAmbulanceWait(), 1e-9);
    }

    @Test
    void remembersTheLongestQueue() {
        stats.onTick(1, 3);
        stats.onTick(2, 9);
        stats.onTick(3, 4);
        assertEquals(9, stats.getSnapshot().maxQueueLength());
    }

    @Test
    void keepsOneHistoryPointEveryInterval() {
        for (int t = 0; t <= 35; t++) {
            stats.onTick(t, 0);
        }
        // échantillons à 0, 10, 20 et 30 s
        assertEquals(4, stats.getHistory().size());
    }

    @Test
    void exportsCsvWithHeaderAndFinalLine() throws IOException {
        stats.onTick(0, 0);
        stats.onTick(10, 2);
        Path file = Files.createTempFile("smarttraffic", ".csv");
        try {
            stats.exportCsv(file);
            List<String> lines = Files.readAllLines(file);
            assertEquals(4, lines.size()); // en-tête + 2 échantillons + ligne finale
            assertTrue(lines.get(0).startsWith("time_s,spawned,arrived"));
            assertTrue(lines.get(3).startsWith("10.0,"));
        } finally {
            Files.deleteIfExists(file);
        }
    }

    @Test
    void rejectsInvalidSampleInterval() {
        assertThrows(IllegalArgumentException.class, () -> new DefaultStatsCollector(0));
    }
}
