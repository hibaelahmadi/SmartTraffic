package com.smarttraffic.simulation;

import java.util.Set;

/** Horloge virtuelle de la simulation (par exemple de 8 h à 18 h) avec vitesse réglable. */
public class SimulationClock {

    /** Vitesses autorisées : x1, x2 et x5. */
    public static final Set<Integer> ALLOWED_SPEEDS = Set.of(1, 2, 5);

    private final double startHour;
    private final double endHour;
    private double elapsedSeconds;
    private int speed = 1;

    public SimulationClock(double startHour, double endHour) {
        if (startHour < 0 || endHour <= startHour || endHour > 24) {
            throw new IllegalArgumentException("Plage horaire invalide : " + startHour + "-" + endHour);
        }
        this.startHour = startHour;
        this.endHour = endHour;
    }

    /** Avance l'heure virtuelle (dt est déjà en secondes de simulation). */
    public void advance(double dt) {
        if (dt < 0) {
            throw new IllegalArgumentException("dt doit être >= 0 : " + dt);
        }
        elapsedSeconds += dt;
    }

    public void setSpeed(int speed) {
        if (!ALLOWED_SPEEDS.contains(speed)) {
            throw new IllegalArgumentException("Vitesse non autorisée (1, 2 ou 5) : " + speed);
        }
        this.speed = speed;
    }

    public int getSpeed() { return speed; }
    public double getElapsedSeconds() { return elapsedSeconds; }

    /** Heure virtuelle en heures décimales (8,5 = 8 h 30). */
    public double getHour() { return startHour + elapsedSeconds / 3600.0; }

    public boolean isFinished() { return elapsedSeconds >= (endHour - startHour) * 3600 - 1e-9; }

    /** Heure au format "08:42". */
    public String format() {
        int totalMinutes = (int) Math.floor(startHour * 60 + elapsedSeconds / 60.0 + 1e-9);
        return String.format("%02d:%02d", totalMinutes / 60 % 24, totalMinutes % 60);
    }
}
