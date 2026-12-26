package com.smarttraffic.simulation;

import com.smarttraffic.common.Direction;
import com.smarttraffic.common.IntersectionState;
import com.smarttraffic.model.city.Intersection;
import com.smarttraffic.model.city.Road;

import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;

/**
 * Photographie d'une intersection à un instant donné (contrat IntersectionState).
 * Construite par P5 à chaque tick, lue par les feux de P3 et P4.
 */
public final class IntersectionSnapshot implements IntersectionState {

    /**
     * Une ambulance n'est « en approche » que si elle est à moins de cette distance (en mètres)
     * de la ligne d'arrêt. Réglage mesuré avec les véhicules de P2 (2 % d'ambulances, 1 h simulée) :
     * à 100 m, la priorité ambulance bloque les trois autres directions pendant que l'ambulance
     * avance dans la file, et le mode intelligent perd jusqu'à 57 % face au mode classique en
     * circulation dense ; à 30 m il gagne 65 %. Plus la distance est courte, moins la priorité
     * coûte au reste de la circulation.
     */
    public static final double AMBULANCE_DETECTION_DISTANCE = 30;

    private final Map<Direction, Integer> waitingCount = new EnumMap<>(Direction.class);
    private final Map<Direction, Double> totalWait = new EnumMap<>(Direction.class);
    private final Map<Direction, Double> maxWait = new EnumMap<>(Direction.class);
    private Direction ambulanceDirection;
    private double ambulanceDistance = Double.MAX_VALUE;

    private IntersectionSnapshot() {
        for (Direction d : Direction.values()) {
            waitingCount.put(d, 0);
            totalWait.put(d, 0.0);
            maxWait.put(d, 0.0);
        }
    }

    /**
     * Construit la photographie : on regarde les véhicules qui sont sur une route
     * arrivant à cette intersection, et on les range selon le côté d'arrivée
     * grâce à {@link Intersection#getDirectionOf(Road)}.
     */
    public static IntersectionSnapshot of(Intersection intersection,
                                          Collection<? extends VehicleView> vehicles) {
        IntersectionSnapshot snapshot = new IntersectionSnapshot();
        for (VehicleView v : vehicles) {
            Road road = v.getCurrentRoad();
            if (road == null || road.getTo() != intersection || v.hasArrived()) {
                continue;
            }
            Direction side = intersection.getDirectionOf(road);
            if (v.isWaiting()) {
                snapshot.waitingCount.merge(side, 1, Integer::sum);
                snapshot.totalWait.merge(side, v.getWaitTime(), Double::sum);
                snapshot.maxWait.merge(side, v.getWaitTime(), Math::max);
            }
            double distanceToLine = road.getLength() - v.getPositionOnRoad();
            if (v.isAmbulance() && distanceToLine <= AMBULANCE_DETECTION_DISTANCE
                    && distanceToLine < snapshot.ambulanceDistance) {
                snapshot.ambulanceDirection = side; // l'ambulance la plus proche de la ligne
                snapshot.ambulanceDistance = distanceToLine;
            }
        }
        return snapshot;
    }

    @Override public int getWaitingCount(Direction d) { return waitingCount.get(d); }
    @Override public double getTotalWaitTime(Direction d) { return totalWait.get(d); }
    @Override public double getMaxWaitTime(Direction d) { return maxWait.get(d); }
    @Override public boolean hasAmbulanceApproaching() { return ambulanceDirection != null; }
    @Override public Direction getAmbulanceDirection() { return ambulanceDirection; }

    @Override
    public String toString() {
        return "IntersectionSnapshot" + waitingCount + (ambulanceDirection != null
                ? " ambulance=" + ambulanceDirection : "");
    }
}
