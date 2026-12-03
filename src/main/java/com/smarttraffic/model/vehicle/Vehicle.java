package com.smarttraffic.model.vehicle;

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

    protected Vehicle(double maxSpeed, double maxAccel, double maxBrake, double length) {
        this.maxSpeed = maxSpeed;
        this.maxAccel = maxAccel;
        this.maxBrake = maxBrake;
        this.length = length;
    }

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

    protected abstract double computeAcceleration();

    public double safeDistance() {
        return 2.0 + speed * 1.5;
    }

    public boolean isWaiting()   { return state == State.ARRETE; }
    public double getWaitTime()  { return waitTime; }
    public double getPosition()  { return position; }
    public double getSpeed()     { return speed; }
    public double getLength()    { return length; }
}