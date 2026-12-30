package com.smarttraffic.model.vehicle;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import com.smarttraffic.common.Direction;
import com.smarttraffic.common.IntersectionState;
import com.smarttraffic.common.LightState;
import com.smarttraffic.common.TrafficStrategy;

class VehicleLightTest {

    private static final double DT = 0.1;

    /** Faux feu : renvoie toujours l'état demandé. */
    private static class FakeStrategy implements TrafficStrategy {
        LightState state;

        FakeStrategy(LightState state) {
            this.state = state;
        }

        @Override
        public void update(IntersectionState s, double dt) { }

        @Override
        public LightState getStateFor(Direction d) {
            return state;
        }
    }

    private void drive(Car car, FakeStrategy light, double stopLine, double seconds) {
        for (int i = 0; i < (int) (seconds / DT); i++) {
            car.updateLight(light, stopLine - car.getPosition());
            car.update(DT);
        }
    }

    @Test
    void sArreteAuRougeLuViaLaStrategie() {
        Car car = new Car();
        car.setApproachDirection(Direction.NORD);
        drive(car, new FakeStrategy(LightState.ROUGE), 100, 60);
        assertEquals(0.0, car.getSpeed(), 1e-9);
        assertTrue(car.getPosition() < 100);
    }

    @Test
    void passeAuVert() {
        Car car = new Car();
        car.setApproachDirection(Direction.NORD);
        drive(car, new FakeStrategy(LightState.VERT), 100, 20);
        assertTrue(car.getPosition() > 100);
    }

    @Test
    void repartQuandLeFeuPasseAuVert() {
        Car car = new Car();
        car.setApproachDirection(Direction.EST);
        FakeStrategy light = new FakeStrategy(LightState.ROUGE);
        drive(car, light, 100, 60);
        assertEquals(0.0, car.getSpeed(), 1e-9);

        light.state = LightState.VERT;
        drive(car, light, 100, 5);
        assertTrue(car.getSpeed() > 0);
    }
}