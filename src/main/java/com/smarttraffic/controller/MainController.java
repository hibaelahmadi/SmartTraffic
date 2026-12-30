package com.smarttraffic.controller;

import com.smarttraffic.model.vehicle.Bus;
import com.smarttraffic.simulation.TrackedVehicle;
import com.smarttraffic.model.light.FixedTimeStrategy;
import com.smarttraffic.ai.SmartStrategy;
import com.smarttraffic.ai.QLearningTrainer;
import com.smarttraffic.ai.TrafficLearningPolicy;
import com.smarttraffic.intelligent.learning.QLearningAgent;
import com.smarttraffic.common.Direction;
import com.smarttraffic.common.IntersectionState;
import com.smarttraffic.common.LightState;
import com.smarttraffic.common.TrafficStrategy;
import com.smarttraffic.model.city.City;
import com.smarttraffic.model.city.Intersection;
import com.smarttraffic.model.city.Road;
import com.smarttraffic.model.city.TestCities;
import com.smarttraffic.simulation.CityTrafficWorld;
import com.smarttraffic.simulation.ComparisonResult;
import com.smarttraffic.simulation.ComparisonRunner;
import com.smarttraffic.simulation.SimulationStats;
import com.smarttraffic.simulation.SimulationConfig;
import com.smarttraffic.simulation.SimulationEngine;
import com.smarttraffic.simulation.SimulationSnapshot;
import com.smarttraffic.simulation.VehicleView;
import com.smarttraffic.simulation.events.Incident;
import com.smarttraffic.simulation.events.IncidentType;
import javafx.animation.AnimationTimer;
import javafx.concurrent.Task;
import javafx.scene.Scene;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import java.io.File;
import java.util.List;
import java.util.function.Supplier;
import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;

/** Relie les commandes de la fenêtre au moteur et dessine la simulation. */
public class MainController {

    private static final double MARGIN = 30;      // pixels autour de la carte
    private static final double LANE_OFFSET = 8;  // mètres entre l'axe et le milieu d'une voie

    @FXML private Pane mapPane;
    @FXML private Canvas mapCanvas;
    @FXML private ComboBox<Integer> speedBox;
    @FXML private Label timeLabel;
    @FXML private Label statusLabel;

    @FXML private ComboBox<String> modeBox;
    @FXML private Label kpiLabel;
    @FXML private Label queueLabel;
    @FXML private Button compareButton;

    private IncidentType pendingType; // incident à placer au prochain clic

    private City city;
    private QLearningAgent agent;
    private ComparisonResult qlResult;
    private SimulationEngine engine;
    private double scale;
    private double originX;
    private double originY;

    @FXML
    private void initialize() {
        city = TestCities.simpleCrossroad();
        modeBox.getItems().addAll("Classique", "Intelligent", "Q-learning");
        modeBox.setValue("Classique");
        engine = createEngine();
        mapCanvas.setOnMouseClicked(e -> placeIncident(e.getX(), e.getY()));

        speedBox.getItems().addAll(1, 2, 5);
        speedBox.setValue(1);

        mapCanvas.widthProperty().bind(mapPane.widthProperty());
        mapCanvas.heightProperty().bind(mapPane.heightProperty());
        mapCanvas.widthProperty().addListener(o -> refresh());
        mapCanvas.heightProperty().addListener(o -> refresh());

        new AnimationTimer() {
            private long last;

            @Override
            public void handle(long now) {
                if (last != 0 && engine.getStatus() == SimulationEngine.Status.RUNNING) {
                    engine.tick(Math.min((now - last) / 1e9, 0.25));
                    refresh();
                }
                last = now;
            }
        }.start();
        refresh();
    }

    @FXML
    private void onStart() {
        if (engine.getStatus() != SimulationEngine.Status.FINISHED) {
            engine.start();
            refresh();
        }
    }

    @FXML
    private void onPause() {
        engine.pause();
        refresh();
    }

    @FXML
    private void onReset() {
        engine.reset();
        refresh();
    }

    @FXML
    private void onSpeedChanged() {
        engine.setSpeed(speedBox.getValue());
    }

    @FXML
    private void onAccident() {
        pendingType = IncidentType.ACCIDENT;
        statusLabel.setText("Cliquez sur une voie : accident");
    }

    @FXML
    private void onWorks() {
        pendingType = IncidentType.TRAVAUX;
        statusLabel.setText("Cliquez sur une voie : travaux");
    }

    /** Ajoute l'incident choisi sur la voie la plus proche du clic. */
    private void placeIncident(double x, double y) {
        if (pendingType == null) {
            return;
        }
        Road nearest = null;
        double best = 2 * LANE_OFFSET * scale; // tolérance autour de la voie
        for (Road road : city.getRoads()) {
            double[] a = point(road, 0, LANE_OFFSET);
            double[] b = point(road, road.getLength(), LANE_OFFSET);
            double dx = b[0] - a[0];
            double dy = b[1] - a[1];
            double t = Math.max(0, Math.min(1, ((x - a[0]) * dx + (y - a[1]) * dy) / (dx * dx + dy * dy)));
            double distance = Math.hypot(x - a[0] - t * dx, y - a[1] - t * dy);
            if (distance < best) {
                best = distance;
                nearest = road;
            }
        }
        if (nearest == null) {
            return;
        }
        boolean works = pendingType == IncidentType.TRAVAUX;
        engine.getIncidentManager().add(
                new Incident(pendingType, nearest, works ? 120 : 60, works ? 0.5 : 0));
        pendingType = null;
        refresh();
    }

    private SimulationConfig baseConfig() {
        return new SimulationConfig(42, city, "classique", FixedTimeStrategy::new);
    }

    private SimulationEngine createEngine() {
        Supplier<TrafficStrategy> strategy = "Intelligent".equals(modeBox.getValue())
                ? SmartStrategy::new : FixedTimeStrategy::new;
        if ("Q-learning".equals(modeBox.getValue())) {
            if (agent == null) { // entraîné une seule fois
                agent = QLearningTrainer.train(city, CityTrafficWorld.factory(0.32, 3.0), 10);
            }
            strategy = () -> new SmartStrategy(new TrafficLearningPolicy(agent));
        }
        return new SimulationEngine(baseConfig().withStrategy(modeBox.getValue(), strategy),
                CityTrafficWorld.factory(0.32, 3.0));
    }

    /** Changer de mode repart de zéro, pour comparer à conditions égales. */
    @FXML
    private void onModeChanged() {
        engine = createEngine();
        engine.setSpeed(speedBox.getValue());
        refresh();
    }

    @FXML
    private void onExport() {
        engine.pause();
        refresh();
        FileChooser chooser = new FileChooser();
        chooser.setInitialFileName("kpi-" + modeBox.getValue().toLowerCase() + ".csv");
        File file = chooser.showSaveDialog(mapCanvas.getScene().getWindow());
        if (file != null) {
            try {
                engine.exportCsv(file.toPath());
            } catch (RuntimeException e) {
                statusLabel.setText("Échec de l'export : " + e.getMessage());
            }
        }
    }

    /** Simule une heure dans chaque mode, en arrière-plan pour ne pas figer la fenêtre. */
    @FXML
    private void onCompare() {
        SimulationConfig base = baseConfig();
        Task<ComparisonResult> task = new Task<>() {
            @Override
            protected ComparisonResult call() {
                QLearningAgent trained = QLearningTrainer.train(city, CityTrafficWorld.factory(0.32, 3.0), 10);
                qlResult = ComparisonRunner.compare(base, CityTrafficWorld.factory(0.32, 3.0),
                        FixedTimeStrategy::new, () -> new SmartStrategy(new TrafficLearningPolicy(trained)), 3600);
                return ComparisonRunner.compare(base, CityTrafficWorld.factory(0.32, 3.0),
                        FixedTimeStrategy::new, SmartStrategy::new, 3600);
            }
        };
        compareButton.setDisable(true);
        task.setOnSucceeded(e -> {
            compareButton.setDisable(false);
            showComparison(task.getValue());
        });
        task.setOnFailed(e -> {
            compareButton.setDisable(false);
            task.getException().printStackTrace();
            statusLabel.setText("Échec de la comparaison");
        });
        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
    }

    private void showComparison(ComparisonResult result) {
        NumberAxis x = new NumberAxis();
        x.setLabel("Temps simulé (min)");
        NumberAxis y = new NumberAxis();
        y.setLabel("Attente moyenne (s)");
        LineChart<Number, Number> chart = new LineChart<>(x, y);
        chart.setCreateSymbols(false);
        chart.setTitle(String.format("Gain sur le classique : intelligent %+.0f %%, Q-learning %+.0f %%",
                result.waitImprovementPercent(), qlResult.waitImprovementPercent()));
        chart.getData().add(series("Classique", result.classicHistory()));
        chart.getData().add(series("Intelligent", result.smartHistory()));
        chart.getData().add(series("Q-learning", qlResult.smartHistory()));
        Stage stage = new Stage();
        stage.setTitle("Comparaison (1 h simulée, même graine)");
        stage.setScene(new Scene(chart, 800, 500));
        stage.show();
    }

    private XYChart.Series<Number, Number> series(String name, List<SimulationStats> history) {
        XYChart.Series<Number, Number> series = new XYChart.Series<>();
        series.setName(name);
        for (SimulationStats s : history) {
            series.getData().add(new XYChart.Data<>(s.timeSeconds() / 60, s.avgWaitSeconds()));
        }
        return series;
    }

    private void showStats(SimulationSnapshot snapshot) {
        SimulationStats s = snapshot.stats();
        kpiLabel.setText(String.format(
                "Véhicules actifs : %d%nArrivés : %d%nAttente moyenne : %.1f s%n"
                        + "Attente maximale : %.0f s%nFile maximale : %d%n"
                        + "Débit : %.1f véh/min%nAttente ambulances : %.1f s",
                s.active(), s.arrived(), s.avgWaitSeconds(), s.maxWaitSeconds(),
                s.maxQueueLength(), s.throughputPerMinute(), s.avgAmbulanceWait()));

        StringBuilder queues = new StringBuilder("En attente par côté :");
        for (Direction d : Direction.values()) {
            int count = 0;
            for (IntersectionState state : snapshot.intersectionStates().values()) {
                count += state.getWaitingCount(d);
            }
            queues.append(String.format("%n%s : %d", d, count));
        }
        queueLabel.setText(queues.toString());
    }

    private void refresh() {
        SimulationSnapshot snapshot = engine.getSnapshot();
        timeLabel.setText(snapshot.time());
        statusLabel.setText(switch (snapshot.status()) {
            case READY -> "Prête";
            case RUNNING -> "En cours";
            case PAUSED -> "En pause";
            case FINISHED -> "Terminée";
        });
        showStats(snapshot);
        draw(snapshot);
    }

    private void draw(SimulationSnapshot snapshot) {
        double w = mapCanvas.getWidth();
        double h = mapCanvas.getHeight();
        GraphicsContext g = mapCanvas.getGraphicsContext2D();
        g.setFill(Color.web("#dfe5df"));
        g.fillRect(0, 0, w, h);
        fitCity(w, h);

        g.setStroke(Color.web("#454b54"));
        g.setLineWidth(2 * LANE_OFFSET * scale);
        for (Road road : city.getRoads()) {
            double length = road.getLength();
            double[] a = point(road, 0, LANE_OFFSET);
            double[] b = point(road, length, LANE_OFFSET);
            g.strokeLine(a[0], a[1], b[0], b[1]);
        }

        for (Incident incident : snapshot.incidents()) {
            Road road = incident.getRoad();
            double[] a = point(road, 0, LANE_OFFSET);
            double[] b = point(road, road.getLength(), LANE_OFFSET);
            g.setStroke(Color.web(incident.closesRoad() ? "#e03131" : "#f59f00", 0.6));
            g.setLineWidth(1.5 * LANE_OFFSET * scale);
            g.strokeLine(a[0], a[1], b[0], b[1]);
        }

        for (VehicleView v : snapshot.vehicles()) {
            if (!v.hasArrived()) {
                double[] p = point(v.getCurrentRoad(),
                        drawnDistance(v.getCurrentRoad(), v.getPositionOnRoad()), LANE_OFFSET);
                boolean bus = v instanceof TrackedVehicle tv && tv.getVehicle() instanceof Bus;
                Color vehicleColor = v.isAmbulance() ? Color.web("#e5484d")
                        : bus ? Color.web("#9b5de5") : Color.web("#7cc4ff");
                dot(g, p, bus ? 7 : 5, vehicleColor);
            }
        }
        g.setFill(Color.web("#23282f"));
        g.setFont(javafx.scene.text.Font.font(14));
        for (Incident incident : snapshot.incidents()) {
            Road road = incident.getRoad();
            double[] p = point(road, road.getLength() / 2, 3 * LANE_OFFSET);
            g.fillText(incident.closesRoad() ? "Accident : fermée" : "Travaux : vitesse ÷ 2",
                    p[0], p[1]);
        }
        snapshot.lights().forEach((intersection, states) -> {
            for (Road road : intersection.getIncomingRoads()) {
                LightState state = states.get(intersection.getDirectionOf(road));
                double[] p = point(road, road.getLength() - 30, 3 * LANE_OFFSET);
                dot(g, p, 5, color(state));
            }
        });
    }

    /** Raccourcit le dessin aux carrefours à feux, pour que les files s'arrêtent avant. */
    private double drawnDistance(Road road, double position) {
        double start = road.getFrom().getIncomingRoads().size() >= 3 ? 22 : 0;
        double end = road.getTo().getIncomingRoads().size() >= 3 ? 22 : 0;
        return start + position * (road.getLength() - start - end) / road.getLength();
    }

    /** Calcule l'échelle pour que toute la ville tienne dans le canvas. */
    private void fitCity(double w, double h) {
        double minX = city.getIntersections().stream().mapToDouble(Intersection::getX).min().orElse(0);
        double maxX = city.getIntersections().stream().mapToDouble(Intersection::getX).max().orElse(1);
        double minY = city.getIntersections().stream().mapToDouble(Intersection::getY).min().orElse(0);
        double maxY = city.getIntersections().stream().mapToDouble(Intersection::getY).max().orElse(1);
        scale = Math.max(0, Math.min((w - 2 * MARGIN) / Math.max(1, maxX - minX),
                (h - 2 * MARGIN) / Math.max(1, maxY - minY)));
        originX = w / 2 - scale * (minX + maxX) / 2;
        originY = h / 2 - scale * (minY + maxY) / 2;
    }

    /** Point à l'écran : "distance" mètres le long de la route, décalé à droite du sens de marche. */
    private double[] point(Road road, double distance, double offset) {
        Intersection from = road.getFrom();
        double ux = (road.getTo().getX() - from.getX()) / road.getLength();
        double uy = (road.getTo().getY() - from.getY()) / road.getLength();
        double x = from.getX() + ux * distance - uy * offset;
        double y = from.getY() + uy * distance + ux * offset;
        return new double[]{originX + scale * x, originY + scale * y};
    }

    private void dot(GraphicsContext g, double[] p, double radius, Color color) {
        double r = radius * scale;
        g.setFill(color);
        g.fillOval(p[0] - r, p[1] - r, 2 * r, 2 * r);
    }

    private Color color(LightState state) {
        return switch (state) {
            case VERT -> Color.web("#2fb344");
            case ORANGE -> Color.web("#f59f00");
            case ROUGE -> Color.web("#e03131");
        };
    }
}

