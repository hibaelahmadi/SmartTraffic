package com.smarttraffic.controller;

import com.smarttraffic.simulation.SimulationEngine;
import javafx.animation.AnimationTimer;
import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;

/** Relie les commandes de la fenêtre au moteur de simulation. */
public class MainController {

    @FXML private Pane mapPane;
    @FXML private Canvas mapCanvas;
    @FXML private ComboBox<Integer> speedBox;
    @FXML private Label timeLabel;
    @FXML private Label statusLabel;

    private SimulationEngine engine; // branché à l'étape suivante

    @FXML
    private void initialize() {
        speedBox.getItems().addAll(1, 2, 5);
        speedBox.setValue(1);

        mapCanvas.widthProperty().bind(mapPane.widthProperty());
        mapCanvas.heightProperty().bind(mapPane.heightProperty());
        mapCanvas.widthProperty().addListener(o -> draw());
        mapCanvas.heightProperty().addListener(o -> draw());

        new AnimationTimer() {
            private long last;

            @Override
            public void handle(long now) {
                if (last != 0 && engine != null) {
                    engine.tick(Math.min((now - last) / 1e9, 0.25));
                    refresh();
                }
                last = now;
            }
        }.start();
        refresh();
    }

    public void setEngine(SimulationEngine engine) {
        this.engine = engine;
        engine.setSpeed(speedBox.getValue());
        refresh();
    }

    @FXML
    private void onStart() {
        if (engine != null && engine.getStatus() != SimulationEngine.Status.FINISHED) {
            engine.start();
        }
    }

    @FXML
    private void onPause() {
        if (engine != null) {
            engine.pause();
        }
    }

    @FXML
    private void onReset() {
        if (engine != null) {
            engine.reset();
            refresh();
        }
    }

    @FXML
    private void onSpeedChanged() {
        if (engine != null) {
            engine.setSpeed(speedBox.getValue());
        }
    }

    private void refresh() {
        timeLabel.setText(engine == null ? "--:--" : engine.getTimeText());
        statusLabel.setText(engine == null ? "Moteur non branché" : engine.getStatus().name());
        draw();
    }

    private void draw() {
        double w = mapCanvas.getWidth();
        double h = mapCanvas.getHeight();
        GraphicsContext g = mapCanvas.getGraphicsContext2D();
        g.setFill(Color.web("#dfe5df"));
        g.fillRect(0, 0, w, h);

        // Carrefour provisoire, à remplacer par le dessin de City
        g.setFill(Color.web("#454b54"));
        g.fillRect(0, h / 2 - 30, w, 60);
        g.fillRect(w / 2 - 30, 0, 60, h);
    }
}
