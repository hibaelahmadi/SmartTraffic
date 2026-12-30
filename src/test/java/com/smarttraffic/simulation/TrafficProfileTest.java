package com.smarttraffic.simulation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TrafficProfileTest {

    @Test
    void rushHoursAreBusierThanMidday() {
        double midday = TrafficProfile.spawnMultiplier(14);
        assertTrue(TrafficProfile.spawnMultiplier(8) > midday);
        assertTrue(TrafficProfile.spawnMultiplier(18) > midday);
    }

    @Test
    void middayIsNormalTraffic() {
        assertEquals(1.0, TrafficProfile.spawnMultiplier(14), 0.01);
    }

    @Test
    void peakDoublesTheRate() {
        assertEquals(2.0, TrafficProfile.spawnMultiplier(8), 0.01);
        assertEquals(2.0, TrafficProfile.spawnMultiplier(18), 0.01);
    }
}
