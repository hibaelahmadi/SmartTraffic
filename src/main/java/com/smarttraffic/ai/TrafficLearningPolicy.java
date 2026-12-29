package com.smarttraffic.ai;

import com.smarttraffic.common.Direction;
import com.smarttraffic.common.IntersectionState;
import com.smarttraffic.intelligent.learning.QLearningAgent;
import com.smarttraffic.intelligent.learning.TrafficAction;
import com.smarttraffic.intelligent.learning.TrafficState;

import java.util.Objects;
import java.util.Optional;

/**
 * Q-learning pour les décisions de durée aux intersections à deux axes.
 * Les observations sont regroupées par tranches de 5 véhicules et 10 secondes.
 */
public final class TrafficLearningPolicy {
    private final QLearningAgent agent;

    public TrafficLearningPolicy(QLearningAgent agent) {
        this.agent = Objects.requireNonNull(agent, "agent");
    }

    public TrafficState observe(IntersectionState state, boolean northSouth) {
        Objects.requireNonNull(state, "state");
        return new TrafficState(
                countBucket(state, Direction.NORD, Direction.SUD),
                countBucket(state, Direction.EST, Direction.OUEST),
                waitBucket(state, Direction.NORD, Direction.SUD),
                waitBucket(state, Direction.EST, Direction.OUEST),
                northSouth);
    }

    public Optional<TrafficAction> choose(IntersectionState state, boolean northSouth) {
        if (state == null) {
            return Optional.empty();
        }
        TrafficState observation = observe(state, northSouth);
        return agent.hasState(observation)
                ? Optional.of(agent.getBestAction(observation)) : Optional.empty();
    }

    /**
     * Apprend à partir d'une transition observée par le simulateur.
     * L'action fournie doit être celle réellement appliquée.
     * La récompense est la diminution du temps d'attente cumulé.
     */
    public void learn(IntersectionState before, boolean previousNorthSouth,
                      TrafficAction action, IntersectionState after, boolean nextNorthSouth,
                      double alpha, double gamma) {
        Objects.requireNonNull(action, "action");
        TrafficState previous = observe(before, previousNorthSouth);
        TrafficState next = observe(after, nextNorthSouth);
        double reward = totalWait(before) - totalWait(after);
        agent.updateQValue(previous, action, reward, next, alpha, gamma);
    }

    private static int countBucket(IntersectionState state, Direction first, Direction second) {
        double count = (double) state.getWaitingCount(first) + state.getWaitingCount(second);
        return (int) Math.min(10, Math.max(0, count / 5));
    }

    private static int waitBucket(IntersectionState state, Direction first, Direction second) {
        double wait = state.getTotalWaitTime(first) + state.getTotalWaitTime(second);
        return (int) Math.min(10, Math.max(0, wait / 10));
    }

    private static double totalWait(IntersectionState state) {
        double total = 0;
        for (Direction direction : Direction.values()) {
            total += state.getTotalWaitTime(direction);
        }
        return total;
    }
}
