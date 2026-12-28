package com.smarttraffic.controller;

import com.smarttraffic.com.smarttraffic.model.light.FixedTimeStrategy; // même import que ComparisonDemo
import com.smarttraffic.common.LightState;
import com.smarttraffic.model.city.City;
import com.smarttraffic.model.city.Intersection;
import com.smarttraffic.model.city.Road;
import com.smarttraffic.model.city.TestCities;
import com.smarttraffic.simulation.CityTrafficWorld;
import com.smarttraffic.simulation.SimulationConfig;
import com.smarttraffic.simulation.SimulationEngine;
import com.smarttraffic.simulation.SimulationSnapshot;
import com.smarttraffic.simulation.VehicleView;
import javafx.animation.AnimationTimer;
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

    private City city;
    private SimulationEngine engine;
    private double scale;
    private double originX;
    private double originY;

    @FXML
    private void initialize() {
        city = TestCities.simpleCrossroad();
        engine = new SimulationEngine(
                new SimulationConfig(42, city, "classique", FixedTimeStrategy::new),
                CityTrafficWorld.factory(0.32, 3.0));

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

    private void refresh() {
        SimulationSnapshot snapshot = engine.getSnapshot();
        timeLabel.setText(snapshot.time());
        statusLabel.setText(switch (snapshot.status()) {
            case READY -> "Prête";
            case RUNNING -> "En cours";
            case PAUSED -> "En pause";
            case FINISHED -> "Terminée";
        });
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

        for (VehicleView v : snapshot.vehicles()) {
            if (!v.hasArrived()) {
                double[] p = point(v.getCurrentRoad(),
                        drawnDistance(v.getCurrentRoad(), v.getPositionOnRoad()), LANE_OFFSET);
                dot(g, p, 5, v.isAmbulance() ? Color.web("#e5484d") : Color.web("#7cc4ff"));
            }
        }

        snapshot.lights().forEach((intersection, states) -> {
            for (Road road : intersection.getIncomingRoads()) {
                LightState state = states.get(intersection.getDirectionOf(road));
                double[] p = point(road, road.getLength() - 30, 3 * LANE_OFFSET);
                dot(g, p, 5, color(state));
            }
        });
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
    private double drawnDistance(Road road, double position) {
        double start = road.getFrom().getIncomingRoads().size() >= 3 ? 22 : 0;
        double end = road.getTo().getIncomingRoads().size() >= 3 ? 22 : 0;
        return start + position * (road.getLength() - start - end) / road.getLength();
    }
}
