package com.smarttraffic.model.vehicle;
import com.smarttraffic.common.Direction;
import com.smarttraffic.common.LightState;
import com.smarttraffic.common.TrafficStrategy;

public abstract class Vehicle {

    public enum State { ROULE, ARRETE, BLOQUE }

    protected double position;      
    protected double speed;         
    protected double acceleration;  
    protected final double maxSpeed;
    protected final double maxAccel;
    protected final double maxBrake;
    protected final double length;
    protected State state = State.ARRETE;
    protected double waitTime;  
    protected Direction approachDirection; // côté d'où le véhicule arrive à l'intersection

    protected Vehicle leader;       
    protected double distanceToRedLight = Double.POSITIVE_INFINITY; 

    protected Vehicle(double maxSpeed, double maxAccel, double maxBrake, double length) {
        this.maxSpeed = maxSpeed;
        this.maxAccel = maxAccel;
        this.maxBrake = maxBrake;
        this.length = length;
    }

    /** Met à jour le véhicule pour un pas de temps dt (en secondes). */
    public void update(double dt) {
        acceleration = computeAcceleration();
        speed = Math.max(0, Math.min(maxSpeed, speed + acceleration * dt));
        position += speed * dt;

        boolean stopped = speed < 0.1;
        state = stopped ? State.ARRETE : State.ROULE;
        if (stopped) {
            waitTime += dt;
        }
    }

    /** Chaque type de véhicule décide de son accélération. */
    protected abstract double computeAcceleration();

    /** Distance minimale à garder avec l'obstacle devant (en mètres). */
    public double safeDistance() {
        return 2.0 + speed * 1.5;
    }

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
    public boolean isWaiting()   { return state == State.ARRETE; }
    public double getWaitTime()  { return waitTime; }
    public double getPosition()  { return position; }
    public double getSpeed()     { return speed; }
    public double getLength()    { return length; }
    public State getState()      { return state; }
}