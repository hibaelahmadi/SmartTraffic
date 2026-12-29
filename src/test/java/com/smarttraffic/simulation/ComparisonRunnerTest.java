package com.smarttraffic.simulation;

import com.smarttraffic.ai.SmartStrategy;
import com.smarttraffic.com.smarttraffic.model.light.FixedTimeStrategy;
import com.smarttraffic.model.city.City;
import com.smarttraffic.model.city.TestCities;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ComparisonRunnerTest {

    private final City city = TestCities.simpleCrossroad();
    private final SimulationConfig base = new SimulationConfig(42, city, "base", FixedTimeStrategy::new);

    @Test
    void bothRunsSeeTheSameArrivals() {
        // 0,24 véhicule/s en tout : circulation fluide
        ComparisonResult r = ComparisonRunner.compare(base, CityTrafficWorld.factory(0.24, 3.0),
                FixedTimeStrategy::new, SmartStrategy::new, 600);
        assertEquals(r.classic().spawned(), r.smart().spawned());
        assertTrue(r.classic().spawned() > 0);
    }

    @Test
    void sameStrategyGivesZeroImprovement() {
        ComparisonResult r = ComparisonRunner.compare(base, CityTrafficWorld.factory(),
                FixedTimeStrategy::new, FixedTimeStrategy::new, 600);
        assertEquals(r.classic(), r.smart());
        assertEquals(0.0, r.waitImprovementPercent(), 1e-9);
    }

    /** Livrable de P4 : en circulation dense, le mode intelligent réduit l'attente moyenne. */
    @Test
    void smartModeReducesWaitUnderHeavyTraffic() {
        ComparisonResult r = ComparisonRunner.compare(base, CityTrafficWorld.factory(0.40, 3.0),
                FixedTimeStrategy::new, SmartStrategy::new, 3600);
        assertTrue(r.smart().avgWaitSeconds() < r.classic().avgWaitSeconds(),
                "classique " + r.classic().avgWaitSeconds() + " s, intelligent " + r.smart().avgWaitSeconds() + " s");
        assertTrue(r.waitImprovementPercent() > 0);
    }

    @Test
    void improvementPercentIsComputedFromAverageWait() {
        SimulationStats classic = new SimulationStats(60, 10, 8, 2, 40, 90, 5, 8, 0);
        SimulationStats smart = new SimulationStats(60, 10, 9, 1, 30, 70, 4, 9, 0);
        ComparisonResult r = new ComparisonResult(classic, smart, List.of(), List.of());
        assertEquals(25.0, r.waitImprovementPercent(), 1e-9);
    }

    @Test
    void improvementIsZeroWhenClassicNeverWaited() {
        SimulationStats none = new SimulationStats(60, 0, 0, 0, 0, 0, 0, 0, 0);
        assertEquals(0.0, new ComparisonResult(none, none, List.of(), List.of()).waitImprovementPercent(), 1e-9);
    }

    @Test
    void returnsBothHistories() {
        ComparisonResult r = ComparisonRunner.compare(base, CityTrafficWorld.factory(),
                FixedTimeStrategy::new, SmartStrategy::new, 120);
        assertFalse(r.classicHistory().isEmpty());
        assertFalse(r.smartHistory().isEmpty());
    }
}
