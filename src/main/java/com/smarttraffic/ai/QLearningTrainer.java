package com.smarttraffic.ai;

import com.smarttraffic.intelligent.learning.QLearningAgent;
import com.smarttraffic.model.city.City;
import com.smarttraffic.simulation.SimulationConfig;
import com.smarttraffic.simulation.SimulationEngine;
import com.smarttraffic.simulation.TrafficWorldFactory;

import java.util.Random;

/** Entraîne un agent Q-learning sur des heures simulées, sans interface. */
public final class QLearningTrainer {

    private QLearningTrainer() { }

    /**
     * @param city     ville utilisée pour l'entraînement
     * @param world    fabrique du trafic
     * @param episodes nombre d'heures simulées
     * @return l'agent entraîné, identique à chaque exécution (graines fixes)
     */
    public static QLearningAgent train(City city, TrafficWorldFactory world, int episodes) {
        QLearningAgent agent = new QLearningAgent();
        Random random = new Random(7);
        for (int i = 0; i < episodes; i++) {
            SimulationConfig config = new SimulationConfig(1000 + i, city, "entrainement",
                    () -> new SmartStrategy(new TrafficLearningPolicy(agent, random)));
            new SimulationEngine(config, world).runFor(3600);
        }
        return agent;
    }
}