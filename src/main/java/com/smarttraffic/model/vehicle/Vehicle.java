package com.smarttraffic.model.vehicle;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.smarttraffic.common.Direction;
import com.smarttraffic.common.LightState;
import com.smarttraffic.common.TrafficStrategy;
import com.smarttraffic.model.city.Intersection;
import com.smarttraffic.model.city.Road;
import com.smarttraffic.model.routing.Rerouter;
import com.smarttraffic.model.routing.Route;

/**
 * Classe de base de tous les véhicules de la simulation.
 * Les sous-classes (Car, Bus, Ambulance) définissent leurs caractéristiques
 * et leur comportement d'accélération.
 */
public abstract class Vehicle {

    public enum State { ROULE, ARRETE, BLOQUE }

    protected double position;      // mètres depuis le début de la route courante
    protected double speed;         // m/s
    protected double acceleration;  // m/s²
    protected final double maxSpeed;
    protected final double maxAccel;
    protected final double maxBrake;
    protected final double length;
    protected State state = State.ARRETE;
    protected double waitTime;      // temps d'attente cumulé (s)

    protected Vehicle leader;       // véhicule juste devant (null s'il n'y en a pas)
    protected double distanceToRedLight = Double.POSITIVE_INFINITY; // infini = feu vert ou pas de feu
    protected Direction approachDirection;

    // Itinéraire
    protected Route route;
    protected int routeIndex;
    protected Road currentRoad;
    protected Intersection destination;
    protected boolean arrived;
    protected double speedFactor = 1.0; // 1 = normal, 0,5 = travaux, 0 = route fermée

    protected Vehicle(double maxSpeed, double maxAccel, double maxBrake, double length) {
        this.maxSpeed = maxSpeed;
        this.maxAccel = maxAccel;
        this.maxBrake = maxBrake;
        this.length = length;
    }

    /** Met à jour le véhicule pour un pas de temps dt (en secondes). */
    public void update(double dt) {
        acceleration = computeAcceleration();
        speed = Math.max(0, Math.min(effectiveMaxSpeed(), speed + acceleration * dt));
        position += speed * dt;
        advanceAlongRoute();

        boolean stopped = speed < 0.1;
        state = stopped ? State.ARRETE : State.ROULE;
        if (stopped && !arrived) {
            waitTime += dt;
        }
    }

    /** Chaque type de véhicule décide de son accélération. */
    protected abstract double computeAcceleration();

    /** Vitesse limite actuelle : min(véhicule, route) multipliée par le facteur d'incident. */
    protected double effectiveMaxSpeed() {
        double limit = maxSpeed;
        if (currentRoad != null) {
            limit = Math.min(limit, currentRoad.getMaxSpeed());
        }
        return limit * speedFactor;
    }

    /** Passe à la route suivante quand la fin de la route courante est atteinte. */
    private void advanceAlongRoute() {
        while (currentRoad != null && position >= currentRoad.getLength()) {
            position -= currentRoad.getLength();
            routeIndex++;
            List<Road> roads = route.getRoads();
            if (routeIndex < roads.size()) {
                currentRoad = roads.get(routeIndex);
            } else {
                currentRoad = null;
                arrived = true;
            }
        }
    }

    /** Distance minimale à garder avec l'obstacle devant (en mètres). */
    public double safeDistance() {
        return 2.0 + speed * 1.5;
    }

    // ----- Itinéraire -----

    /** Place le véhicule au début de la première route de l'itinéraire. */
    public void setRoute(Route route) {
        this.route = route;
        this.routeIndex = 0;
        this.position = 0;
        this.arrived = false;
        List<Road> roads = (route == null) ? List.of() : route.getRoads();
        this.currentRoad = roads.isEmpty() ? null : roads.get(0);
    }

    public Route getRoute()                 { return route; }
    public Road getCurrentRoad()            { return currentRoad; }
    public Intersection getDestination()    { return destination; }
    public void setDestination(Intersection destination) { this.destination = destination; }
    public boolean hasArrived()             { return arrived; }

    /** Facteur de vitesse de la route courante, fourni par IncidentManager.getSpeedFactor(road). */
    public void setSpeedFactor(double factor) {
        this.speedFactor = Math.max(0.0, Math.min(1.0, factor));
    }

    public double getSpeedFactor() {
        return speedFactor;
    }

    /**
     * Recalcule l'itinéraire si une route restante est bloquée.
     * La route courante est conservée : le véhicule la termine, puis prend le nouveau trajet.
     *
     * @return true si l'itinéraire a été remplacé, false sinon (rien de bloqué, ou il faut attendre)
     */
    public boolean reroute(Rerouter rerouter, Set<Road> blockedRoads) {
        if (rerouter == null || route == null || destination == null
                || currentRoad == null || arrived) {
            return false;
        }
        List<Road> all = route.getRoads();
        if (routeIndex + 1 >= all.size()) {
            return false; // plus aucune route après la route courante
        }

        Route remaining = new Route(new ArrayList<>(all.subList(routeIndex + 1, all.size())));
        Route result = rerouter.update(currentRoad.getTo(), destination, remaining, blockedRoads);

        if (result == null || result == remaining) {
            return false; // pas de chemin (attendre), ou trajet inchangé
        }

        List<Road> newRoads = new ArrayList<>();
        newRoads.add(currentRoad);
        newRoads.addAll(result.getRoads());
        this.route = new Route(newRoads);
        this.routeIndex = 0; // currentRoad est maintenant la première route du nouveau trajet
        return true;
    }

    // ----- Obstacles : leader et feux -----

    public void setLeader(Vehicle leader) {
        this.leader = leader;
    }

    /** Distance jusqu'au feu rouge devant (Double.POSITIVE_INFINITY si vert). */
    public void setDistanceToRedLight(double distance) {
        this.distanceToRedLight = distance;
    }

    public void setApproachDirection(Direction direction) {
        this.approachDirection = direction;
    }

    public Direction getApproachDirection() {
        return approachDirection;
    }

    /**
     * Lit le feu de l'intersection devant le véhicule.
     * @param strategy stratégie de feux de l'intersection (classique ou intelligente)
     * @param distanceToStopLine distance jusqu'à la ligne d'arrêt (en mètres)
     */
    public void updateLight(TrafficStrategy strategy, double distanceToStopLine) {
        if (strategy == null || approachDirection == null) {
            distanceToRedLight = Double.POSITIVE_INFINITY;
            return;
        }
        LightState light = strategy.getStateFor(approachDirection);
        distanceToRedLight = (light == LightState.VERT)
                ? Double.POSITIVE_INFINITY
                : distanceToStopLine;
    }

    /** Freine si l'obstacle (leader ou feu rouge) est plus près que la distance de sécurité. */
    protected double followingAcceleration() {
        double gap = Double.POSITIVE_INFINITY;
        if (leader != null) {
            gap = leader.position - leader.length - position;
        }
        gap = Math.min(gap, distanceToRedLight);
        return gap < safeDistance() ? -maxBrake : maxAccel;
    }

    // Informations lues par P5 (IntersectionState) et par l'interface
    public boolean isWaiting()   { return state == State.ARRETE && !arrived; }
    public double getWaitTime()  { return waitTime; }
    public double getPosition()  { return position; }
    public double getSpeed()     { return speed; }
    public double getLength()    { return length; }
    public State getState()      { return state; }
}