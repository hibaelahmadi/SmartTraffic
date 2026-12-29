package com.smarttraffic.ai;

import com.smarttraffic.common.Direction;
import com.smarttraffic.common.IntersectionState;
import com.smarttraffic.common.TrafficStrategy;
import com.smarttraffic.intelligent.learning.QLearningAgent;
import com.smarttraffic.intelligent.learning.TrafficAction;
import org.junit.jupiter.api.Test;

import static com.smarttraffic.common.Direction.*;
import static com.smarttraffic.common.LightState.*;
import static org.junit.jupiter.api.Assertions.*;

class SmartStrategyTest {
    private final TrafficStrategy strategy = new SmartStrategy();

    @Test
    void emptyIntersectionAlternatesWithoutConflictingGreens() {
        strategy.update(null, 29);
        assertEquals(VERT, strategy.getStateFor(NORD));
        assertEquals(VERT, strategy.getStateFor(SUD));
        assertEquals(ROUGE, strategy.getStateFor(EST));
        strategy.update(null, 1);
        assertEquals(ORANGE, strategy.getStateFor(NORD));
        strategy.update(null, 5);
        assertEquals(ROUGE, strategy.getStateFor(NORD));
        assertEquals(VERT, strategy.getStateFor(OUEST));
    }

    @Test
    void saturatedAxisGetsAtMost45SecondsAndOtherAxisAtLeast15() {
        var state = new Snapshot(NORD, 20, 100, 0, null);
        strategy.update(state, 44);
        assertEquals(VERT, strategy.getStateFor(NORD));
        strategy.update(state, 6);
        assertEquals(VERT, strategy.getStateFor(EST));
        strategy.update(state, 14);
        assertEquals(VERT, strategy.getStateFor(EST));
        strategy.update(state, 1);
        assertEquals(ORANGE, strategy.getStateFor(EST));
    }

    @Test
    void accumulatedWaitingTimeContributesToTheScore() {
        var state = new Snapshot(NORD, 0, 40, 0, null);
        strategy.update(state, 30);
        assertEquals(VERT, strategy.getStateFor(NORD));
    }

    @Test
    void longWaitOnRedAxisCanShortenCurrentGreen() {
        strategy.update(new Snapshot(NORD, 20, 100, 0, null), 20);
        var state = new Snapshot(EST, 1, 50, 50, null);
        strategy.update(state, 1);
        assertEquals(ORANGE, strategy.getStateFor(NORD));
        strategy.update(state, 4);
        assertEquals(VERT, strategy.getStateFor(EST));
    }

    @Test
    void briefSpikeDoesNotReplanCurrentGreenOrMaximizeTheNextOne() {
        strategy.update(null, 29);
        strategy.update(new Snapshot(EST, 20, 100, 0, null), 1);
        assertEquals(ORANGE, strategy.getStateFor(NORD));
        strategy.update(null, 5);
        strategy.update(null, 31);
        assertEquals(ORANGE, strategy.getStateFor(EST));
    }

    @Test
    void ambulanceGetsExclusiveGreenAfterFullOrangeThenNormalCycleResumes() {
        var state = new Snapshot(EST, 0, 0, 0, EST);
        strategy.update(state, 1);
        assertEquals(ORANGE, strategy.getStateFor(NORD));
        strategy.update(state, 4);
        assertEquals(ROUGE, strategy.getStateFor(EST));
        strategy.update(state, 1);
        assertEquals(VERT, strategy.getStateFor(EST));
        assertEquals(ROUGE, strategy.getStateFor(OUEST));
        assertEquals(ROUGE, strategy.getStateFor(NORD));
        strategy.update(state, 60);
        assertEquals(VERT, strategy.getStateFor(EST));
        strategy.update(null, 30);
        assertEquals(ORANGE, strategy.getStateFor(EST));
        strategy.update(null, 5);
        assertEquals(VERT, strategy.getStateFor(NORD));
    }

    @Test
    void largeTickKeepsRemainderAcrossCycles() {
        strategy.update(null, 70_035);
        assertEquals(VERT, strategy.getStateFor(EST));
    }

    @Test
    void rejectsInvalidTimeSteps() {
        assertThrows(IllegalArgumentException.class, () -> strategy.update(null, -1));
        assertThrows(IllegalArgumentException.class, () -> strategy.update(null, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> strategy.update(null, Double.POSITIVE_INFINITY));
    }

    @Test
    void learnedChangeShortensGreenAfterMinimum() {
        var state = new Snapshot(NORD, 20, 100, 0, null);
        var agent = new QLearningAgent();
        var policy = new TrafficLearningPolicy(agent);
        agent.setQValue(policy.observe(state, true), TrafficAction.REQUEST_PHASE_CHANGE, 1);
        TrafficStrategy strategy = new SmartStrategy(policy);

        strategy.update(state, 14);
        assertEquals(VERT, strategy.getStateFor(NORD));
        strategy.update(state, 1);
        assertEquals(ORANGE, strategy.getStateFor(NORD));
        assertEquals(ROUGE, strategy.getStateFor(EST));
        strategy.update(state, 5);
        assertEquals(VERT, strategy.getStateFor(EST));
    }

    @Test
    void learningUsesWaitingTimeReductionAndSeparatesAxes() {
        var before = new Snapshot(NORD, 20, 100, 0, null);
        var after = new Snapshot(NORD, 10, 40, 0, null);
        var agent = new QLearningAgent();
        var policy = new TrafficLearningPolicy(agent);

        policy.learn(before, true, TrafficAction.KEEP_PHASE, after, false, 0.5, 0.9);

        assertEquals(30.0, agent.getQValue(policy.observe(before, true), TrafficAction.KEEP_PHASE));
        assertTrue(policy.choose(before, false).isEmpty());
    }

    private record Snapshot(Direction queue, int count, double totalWait, double maxWait,
                            Direction ambulance) implements IntersectionState {
        public int getWaitingCount(Direction direction) {
            return direction == queue ? count : 0;
        }

        public double getTotalWaitTime(Direction direction) {
            return direction == queue ? totalWait : 0;
        }

        public double getMaxWaitTime(Direction direction) {
            return direction == queue ? maxWait : 0;
        }

        public boolean hasAmbulanceApproaching() {
            return ambulance != null;
        }

        public Direction getAmbulanceDirection() {
            return ambulance;
        }
    }
}
