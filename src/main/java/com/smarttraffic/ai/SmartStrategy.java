package com.smarttraffic.ai;

import com.smarttraffic.common.Direction;
import com.smarttraffic.common.IntersectionState;
import com.smarttraffic.common.LightState;
import com.smarttraffic.common.TrafficStrategy;

import java.util.Objects;

/**
 * Cycle adaptatif d'une intersection à deux axes. Créer une instance par
 * intersection. Les durées et les temps d'attente sont exprimés en secondes.
 */
public final class SmartStrategy implements TrafficStrategy {
    private static final double MIN_GREEN = 15;
    private static final double MAX_GREEN = 45;
    private static final double ORANGE = 5;
    private static final double WAIT_WEIGHT = 0.1;
    private static final double SMOOTHING_TIME = 10;
    private static final double MAX_WAIT = 50;

    private boolean northSouth = true;
    private boolean green = true;
    private boolean initialized;
    private double elapsed;
    private double plannedGreen;
    private double northSouthShare = 0.5;
    private Direction ambulanceGreen;

    /**
     * Avance le cycle avec la photographie fournie par le moteur.
     * Une photographie nulle correspond à une intersection vide.
     * @throws IllegalArgumentException si dt est négatif ou non fini
     */
    @Override
    public void update(IntersectionState state, double dt) {
        if (!Double.isFinite(dt) || dt < 0) {
            throw new IllegalArgumentException("dt doit être fini et positif ou nul");
        }

        double ns = score(state, Direction.NORD) + score(state, Direction.SUD);
        double eo = score(state, Direction.EST) + score(state, Direction.OUEST);
        double weight = initialized ? -Math.expm1(-dt / SMOOTHING_TIME) : 1;
        double targetShare = ns + eo == 0 ? 0.5 : ns / (ns + eo);
        northSouthShare += weight * (targetShare - northSouthShare);
        if (!initialized) {
            initialized = true;
            plannedGreen = greenDuration(northSouth);
        }

        Direction ambulance = state != null && state.hasAmbulanceApproaching()
                ? state.getAmbulanceDirection() : null;
        if (ambulance != null) {
            prioritize(ambulance, dt);
            return;
        }
        if (ambulanceGreen != null) {
            ambulanceGreen = null;
            plannedGreen = greenDuration(northSouth);
        }

        double duration = green ? Math.max(elapsed, effectiveGreen(state, northSouth, plannedGreen)) : ORANGE;
        double remaining = duration - elapsed;
        if (dt < remaining) {
            elapsed += dt;
            return;
        }
        dt -= remaining;
        nextPhase();

        // Sur ce tick les scores et les attentes de la photographie restent constants.
        double cycle = effectiveGreen(state, true, greenDuration(true))
                + effectiveGreen(state, false, greenDuration(false)) + 2 * ORANGE;
        dt %= cycle;
        duration = green ? effectiveGreen(state, northSouth, plannedGreen) : ORANGE;
        while (dt >= duration) {
            dt -= duration;
            nextPhase();
            duration = green ? effectiveGreen(state, northSouth, plannedGreen) : ORANGE;
        }
        elapsed = dt;
    }

    /** Renvoie le feu visible par les véhicules qui arrivent de cette direction. */
    @Override
    public LightState getStateFor(Direction direction) {
        Objects.requireNonNull(direction, "direction");
        if (ambulanceGreen != null) {
            return ambulanceGreen == direction ? LightState.VERT : LightState.ROUGE;
        }
        if (isNorthSouth(direction) != northSouth) {
            return LightState.ROUGE;
        }
        return green ? LightState.VERT : LightState.ORANGE;
    }

    private void prioritize(Direction ambulance, double dt) {
        boolean targetAxis = isNorthSouth(ambulance);
        if (green && northSouth != targetAxis) {
            green = false;
            ambulanceGreen = null;
            elapsed = 0;
            return;
        }
        if (!green && northSouth != targetAxis && elapsed + dt < ORANGE) {
            elapsed += dt;
            return;
        }
        northSouth = targetAxis;
        green = true;
        ambulanceGreen = ambulance;
        elapsed = 0;
    }

    private void nextPhase() {
        if (!green) {
            northSouth = !northSouth;
            plannedGreen = greenDuration(northSouth);
        }
        green = !green;
        elapsed = 0;
    }

    private double greenDuration(boolean axis) {
        double share = axis ? northSouthShare : 1 - northSouthShare;
        return MIN_GREEN + (MAX_GREEN - MIN_GREEN) * share;
    }

    private static double effectiveGreen(IntersectionState state, boolean axis, double planned) {
        if (state == null) {
            return planned;
        }
        double opposingWait = axis
                ? Math.max(state.getMaxWaitTime(Direction.EST), state.getMaxWaitTime(Direction.OUEST))
                : Math.max(state.getMaxWaitTime(Direction.NORD), state.getMaxWaitTime(Direction.SUD));
        return opposingWait >= MAX_WAIT ? MIN_GREEN : planned;
    }

    private static double score(IntersectionState state, Direction direction) {
        return state == null ? 0
                : state.getWaitingCount(direction) + WAIT_WEIGHT * state.getTotalWaitTime(direction);
    }

    private static boolean isNorthSouth(Direction direction) {
        return direction == Direction.NORD || direction == Direction.SUD;
    }
}
