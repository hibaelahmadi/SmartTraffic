package com.smarttraffic.simulation.demo;

import com.smarttraffic.ai.SmartStrategy;
import com.smarttraffic.com.smarttraffic.model.light.FixedTimeStrategy; // package de P3 tel qu'il est aujourd'hui
import com.smarttraffic.model.city.TestCities;
import com.smarttraffic.simulation.ComparisonResult;
import com.smarttraffic.simulation.CityTrafficWorld;
import com.smarttraffic.simulation.ComparisonRunner;
import com.smarttraffic.simulation.SimulationConfig;
import com.smarttraffic.simulation.SimulationEngine;

import java.nio.file.Path;

/**
 * Démonstration en ligne de commande : même ville, même graine, une heure simulée,
 * feux classiques contre feux intelligents, pour trois niveaux de circulation.
 * Exporte aussi un CSV par mode pour le dernier scénario.
 */
public final class ComparisonDemo {

    private ComparisonDemo() { }

    public static void main(String[] args) {
        long seed = args.length > 0 ? Long.parseLong(args[0]) : 42;
        SimulationConfig base = new SimulationConfig(seed, TestCities.simpleCrossroad(),
                "base", FixedTimeStrategy::new);

        String[] names = {"fluide", "dense", "très dense"};
        double[] rates = {0.24, 0.32, 0.40}; // véhicules/s au total en circulation normale

        System.out.println("Graine " + seed + ", 1 h simulée, axe Nord/Sud 3 fois plus chargé");
        System.out.printf("%-11s | %-22s | %-22s | %s%n", "scénario", "classique (attente moy.)",
                "intelligent (attente moy.)", "gain");
        for (int i = 0; i < names.length; i++) {
            ComparisonResult r = ComparisonRunner.compare(base, CityTrafficWorld.factory(rates[i], 3.0),
                    FixedTimeStrategy::new, SmartStrategy::new, 3600);
            System.out.printf("%-11s | %19.1f s | %21.1f s | %+.0f %%%n", names[i],
                    r.classic().avgWaitSeconds(), r.smart().avgWaitSeconds(), r.waitImprovementPercent());
        }

        for (String mode : new String[]{"classique", "intelligent"}) {
            SimulationEngine engine = new SimulationEngine(
                    base.withStrategy(mode, mode.equals("classique") ? FixedTimeStrategy::new : SmartStrategy::new),
                    CityTrafficWorld.factory(rates[2], 3.0));
            engine.runFor(3600);
            Path file = Path.of("kpi-" + mode + ".csv");
            engine.exportCsv(file);
            System.out.println("CSV écrit : " + file.toAbsolutePath());
        }
    }
}
