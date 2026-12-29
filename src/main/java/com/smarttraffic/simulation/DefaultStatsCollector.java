package com.smarttraffic.simulation;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Calcule les KPI communs : attente moyenne, attente maximale, file maximale,
 * débit et attente moyenne des ambulances. Garde un historique en mémoire
 * (un point toutes les {@code sampleInterval} secondes) et sait l'exporter en CSV.
 */
public class DefaultStatsCollector implements StatsCollector {

    private final double sampleInterval;
    private final Map<String, Double> waitByVehicle = new HashMap<>();
    private final List<SimulationStats> history = new ArrayList<>();

    private double now;
    private double nextSample;
    private int spawned;
    private int arrived;
    private int maxQueue;
    private double totalWait;
    private double maxWait;
    private int ambulanceCount;
    private double ambulanceWait;

    public DefaultStatsCollector(double sampleInterval) {
        if (sampleInterval <= 0) {
            throw new IllegalArgumentException("L'intervalle d'échantillonnage doit être > 0");
        }
        this.sampleInterval = sampleInterval;
    }

    @Override
    public void onVehicleSpawned(VehicleView v, double time) {
        if (waitByVehicle.putIfAbsent(v.getId(), 0.0) == null) {
            spawned++;
            if (v.isAmbulance()) {
                ambulanceCount++;
            }
        }
    }

    @Override
    public void onVehicleWaiting(VehicleView v, double dt) {
        double total = waitByVehicle.merge(v.getId(), dt, Double::sum);
        totalWait += dt;
        maxWait = Math.max(maxWait, total);
        if (v.isAmbulance()) {
            ambulanceWait += dt;
        }
    }

    @Override
    public void onVehicleArrived(VehicleView v, double time) {
        arrived++;
    }

    /**
     * Appelé par le moteur à la fin de chaque tick.
     *
     * @param time        temps de simulation écoulé
     * @param queueLength plus grande file d'attente sur une route à cet instant
     */
    public void onTick(double time, int queueLength) {
        now = time;
        maxQueue = Math.max(maxQueue, queueLength);
        if (time >= nextSample) {
            history.add(getSnapshot());
            nextSample += sampleInterval;
        }
    }

    @Override
    public SimulationStats getSnapshot() {
        double avg = spawned == 0 ? 0 : totalWait / spawned;
        double throughput = now <= 0 ? 0 : arrived / (now / 60.0);
        double ambulanceAvg = ambulanceCount == 0 ? 0 : ambulanceWait / ambulanceCount;
        return new SimulationStats(now, spawned, arrived, spawned - arrived,
                avg, maxWait, maxQueue, throughput, ambulanceAvg);
    }

    /** @return l'historique des KPI (lecture seule), utile pour les graphiques */
    public List<SimulationStats> getHistory() {
        return Collections.unmodifiableList(history);
    }

    /**
     * Écrit l'historique dans un fichier CSV (une ligne par échantillon, plus la ligne finale).
     *
     * @throws UncheckedIOException si le fichier ne peut pas être écrit
     */
    public void exportCsv(Path file) {
        List<String> lines = new ArrayList<>();
        lines.add("time_s,spawned,arrived,active,avg_wait_s,max_wait_s,max_queue,"
                + "throughput_per_min,avg_ambulance_wait_s");
        for (SimulationStats s : history) {
            lines.add(csvLine(s));
        }
        lines.add(csvLine(getSnapshot()));
        try {
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Export CSV impossible : " + file, e);
        }
    }

    private static String csvLine(SimulationStats s) {
        return String.format(Locale.ROOT, "%.1f,%d,%d,%d,%.2f,%.2f,%d,%.2f,%.2f",
                s.timeSeconds(), s.spawned(), s.arrived(), s.active(), s.avgWaitSeconds(),
                s.maxWaitSeconds(), s.maxQueueLength(), s.throughputPerMinute(),
                s.avgAmbulanceWait());
    }
}
