package com.smarttraffic.simulation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SimulationClockTest {

    @Test
    void startsAtStartHour() {
        SimulationClock clock = new SimulationClock(8, 18);
        assertEquals("08:00", clock.format());
        assertEquals(8.0, clock.getHour(), 1e-9);
        assertFalse(clock.isFinished());
    }

    @Test
    void advanceMovesVirtualTime() {
        SimulationClock clock = new SimulationClock(8, 18);
        clock.advance(1800);
        assertEquals("08:30", clock.format());
        assertEquals(8.5, clock.getHour(), 1e-9);
        assertEquals(1800, clock.getElapsedSeconds(), 1e-9);
    }

    @Test
    void finishesAtEndHour() {
        SimulationClock clock = new SimulationClock(8, 9);
        clock.advance(3599);
        assertFalse(clock.isFinished());
        clock.advance(1);
        assertTrue(clock.isFinished());
    }

    @Test
    void acceptsOnlySpeeds1And2And5() {
        SimulationClock clock = new SimulationClock(8, 18);
        for (int speed : new int[]{1, 2, 5}) {
            clock.setSpeed(speed);
            assertEquals(speed, clock.getSpeed());
        }
        assertThrows(IllegalArgumentException.class, () -> clock.setSpeed(3));
        assertEquals(5, clock.getSpeed()); // la valeur refusée ne change rien
    }

    @Test
    void rejectsInvalidValues() {
        assertThrows(IllegalArgumentException.class, () -> new SimulationClock(18, 8));
        assertThrows(IllegalArgumentException.class, () -> new SimulationClock(-1, 8));
        assertThrows(IllegalArgumentException.class, () -> new SimulationClock(8, 25));
        assertThrows(IllegalArgumentException.class, () -> new SimulationClock(8, 18).advance(-1));
    }
}
