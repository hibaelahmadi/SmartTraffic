package com.smarttraffic.common;

/** Une stratégie de feux : classique (P3) ou intelligente (P4). */
public interface TrafficStrategy {
    void update(IntersectionState state, double dt);
    LightState getStateFor(Direction d);
}
