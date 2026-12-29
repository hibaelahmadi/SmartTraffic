package com.smarttraffic.simulation;

import com.smarttraffic.model.city.City;
import com.smarttraffic.model.city.TestCities;
import com.smarttraffic.ai.SmartStrategy;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class SimulationConfigTest {

    private final City city = TestCities.simpleCrossroad();

    @Test
    void sameSeedAndPurposeGiveSameNumbers() {
        SimulationConfig config = new SimulationConfig(7, city, "smart", SmartStrategy::new);
        Random a = config.newRandom("vehicles");
        Random b = config.newRandom("vehicles");
        for (int i = 0; i < 10; i++) {
            assertEquals(a.nextInt(), b.nextInt());
        }
    }

    @Test
    void differentPurposesHaveDifferentStreams() {
        SimulationConfig config = new SimulationConfig(7, city, "smart", SmartStrategy::new);
        assertNotEquals(config.newRandom("vehicles").nextLong(), config.newRandom("incidents").nextLong());
    }

    @Test
    void withStrategyKeepsEverythingElse() {
        SimulationConfig smart = new SimulationConfig(7, city, "smart", SmartStrategy::new, 0.01, 8, 12, 0.2);
        SimulationConfig other = smart.withStrategy("autre", SmartStrategy::new);
        assertEquals("autre", other.getStrategyName());
        assertEquals(7, other.getSeed());
        assertSame(city, other.getCity());
        assertEquals(0.01, other.getIncidentProbabilityPerSecond(), 1e-12);
        assertEquals(12, other.getEndHour(), 1e-12);
        assertEquals(0.2, other.getTimeStep(), 1e-12);
    }

    @Test
    void newStrategyGivesAFreshInstanceEachTime() {
        SimulationConfig config = new SimulationConfig(7, city, "smart", SmartStrategy::new);
        assertNotSame(config.newStrategy(), config.newStrategy());
    }

    @Test
    void rejectsInvalidValues() {
        assertThrows(NullPointerException.class, () -> new SimulationConfig(1, null, "x", SmartStrategy::new));
        assertThrows(IllegalArgumentException.class,
                () -> new SimulationConfig(1, city, "x", SmartStrategy::new, 2.0, 8, 18, 0.1));
        assertThrows(IllegalArgumentException.class,
                () -> new SimulationConfig(1, city, "x", SmartStrategy::new, 0, 18, 8, 0.1));
        assertThrows(IllegalArgumentException.class,
                () -> new SimulationConfig(1, city, "x", SmartStrategy::new, 0, 8, 18, 0));
    }
}
