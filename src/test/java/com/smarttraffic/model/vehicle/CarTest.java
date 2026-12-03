package com.smarttraffic.model.vehicle;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class CarTest {

    private static final double DT = 0.1;

    private void run(Vehicle v, double seconds) {
        for (int i = 0; i < (int) (seconds / DT); i++) {
            v.update(DT);
        }
    }

    @Test
    void voitureSeuleAccelere() {
        Car car = new Car();
        run(car, 1.0);
        assertTrue(car.getSpeed() > 0);
    }

    @Test
    void neDepassePasLaVitesseMax() {
        Car car = new Car();
        run(car, 30);
        assertEquals(14.0, car.getSpeed(), 1e-9);
    }

    @Test
    void resteDerriereLeaderArrete() {
        Car leader = new Car();
        leader.position = 100;
        Car follower = new Car();
        follower.setLeader(leader);

        run(follower, 60);

        assertEquals(0.0, follower.getSpeed(), 1e-9);
        assertTrue(follower.getPosition() < leader.getPosition() - leader.getLength());
    }

    @Test
    void sArreteAvantFeuRouge() {
        Car car = new Car();
        for (int i = 0; i < 600; i++) {
            car.setDistanceToRedLight(100 - car.getPosition());
            car.update(DT);
        }
        assertEquals(0.0, car.getSpeed(), 1e-9);
        assertTrue(car.getPosition() < 100);
    }

    @Test
    void repartAuVert() {
        Car car = new Car();
        car.setDistanceToRedLight(0);
        run(car, 2);
        assertEquals(0.0, car.getSpeed(), 1e-9);

        car.setDistanceToRedLight(Double.POSITIVE_INFINITY);
        run(car, 3);
        assertTrue(car.getSpeed() > 0);
    }

    @Test
    void tempsAttenteAugmenteQuandArrete() {
        Car car = new Car();
        car.setDistanceToRedLight(0);
        run(car, 1.0);
        assertEquals(1.0, car.getWaitTime(), 1e-9);
    }
}