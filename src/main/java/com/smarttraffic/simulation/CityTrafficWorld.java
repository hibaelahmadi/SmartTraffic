package com.smarttraffic.simulation;

import com.smarttraffic.common.TrafficStrategy;
import com.smarttraffic.model.city.City;
import com.smarttraffic.model.city.Intersection;
import com.smarttraffic.model.city.Road;
import com.smarttraffic.model.routing.DijkstraPathFinder;
import com.smarttraffic.model.routing.PathFinder;
import com.smarttraffic.model.routing.Rerouter;
import com.smarttraffic.model.routing.Route;
import com.smarttraffic.model.vehicle.Vehicle;
import com.smarttraffic.model.vehicle.VehicleSpawner;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Le monde des véhicules : relie les véhicules de P2 à la ville (P1), aux feux (P3/P4),
 * aux itinéraires et incidents (P6). Les véhicules apparaissent aux extrémités de la ville
 * (bouts de rue), suivent un chemin Dijkstra et disparaissent à leur destination.
 *
 * <p>À chaque tick, pour chaque véhicule : {@code setSpeedFactor}, {@code reroute},
 * {@code updateLight}, puis {@code update(dt)}.
 *
 * <p>Les tirages aléatoires ne dépendent jamais de l'état de la circulation : deux simulations
 * de même graine voient exactement les mêmes arrivées, quelle que soit la stratégie de feux.
 */
public final class CityTrafficWorld implements TrafficWorld {

    /** 0,32 véhicule/s en tout (circulation normale), axe Nord/Sud 3 fois plus chargé. */
    public static TrafficWorldFactory factory() {
        return factory(0.32, 3.0);
    }

    /**
     * @param totalRatePerSecond véhicules par seconde, toutes entrées confondues, en circulation normale
     *                           (multiplié par le profil horaire : x2 aux heures de pointe)
     * @param northSouthBias     charge de chaque entrée Nord/Sud par rapport à Est/Ouest (1 = égale)
     */
    public static TrafficWorldFactory factory(double totalRatePerSecond, double northSouthBias) {
        return factory(totalRatePerSecond, northSouthBias, Set.of());
    }

    /**
     * Comme {@link #factory(double, double)}, avec les intersections d'entrée et de sortie choisies
     * (par identifiant). Sans liste, ce sont les bouts de rue : les intersections d'où part une seule route.
     */
    public static TrafficWorldFactory factory(double totalRatePerSecond, double northSouthBias,
                                              Set<String> borderIds) {
        if (totalRatePerSecond <= 0 || northSouthBias <= 0) {
            throw new IllegalArgumentException("Débit et biais doivent être > 0");
        }
        return config -> new CityTrafficWorld(config, totalRatePerSecond, northSouthBias, borderIds);
    }

    private final Random routeRandom;
    private final VehicleSpawner spawner;
    private final PathFinder pathFinder = new DijkstraPathFinder();
    private final Rerouter rerouter = new Rerouter(pathFinder);
    private final double totalRate;
    private final List<Intersection> borderNodes = new ArrayList<>();
    private final List<Double> entryWeights = new ArrayList<>();
    private final double weightSum;
    private final List<TrackedVehicle> vehicles = new ArrayList<>();
    private int counter;

    private CityTrafficWorld(SimulationConfig config, double totalRate, double northSouthBias,
                             Set<String> borderIds) {
        City city = config.getCity();
        this.totalRate = totalRate;
        this.routeRandom = config.newRandom("routes");
        this.spawner = new VehicleSpawner(config.newRandom("spawner"), 1.0 / totalRate);
        for (Intersection i : city.getIntersections()) {
            boolean border = borderIds.isEmpty()
                    ? i.getOutgoingRoads().size() == 1   // bout de rue : entrée et sortie de la ville
                    : borderIds.contains(i.getId());
            if (border && !i.getOutgoingRoads().isEmpty()) {
                borderNodes.add(i);
                entryWeights.add(isVertical(i.getOutgoingRoads().get(0)) ? northSouthBias : 1.0);
            }
        }
        if (borderNodes.size() < 2) {
            throw new IllegalArgumentException("Il faut au moins deux entrées/sorties dans la ville : "
                    + borderNodes.stream().map(Intersection::getId).collect(Collectors.toList()));
        }
        this.weightSum = entryWeights.stream().mapToDouble(Double::doubleValue).sum();
    }

    @Override
    public void update(double dt, WorldContext ctx) {
        spawn(dt, ctx);

        // Véhicules groupés par route, tête de file en premier
        Map<Road, List<TrackedVehicle>> byRoad = new LinkedHashMap<>();
        for (TrackedVehicle tv : vehicles) {
            byRoad.computeIfAbsent(tv.getCurrentRoad(), r -> new ArrayList<>()).add(tv);
        }
        Set<Road> blocked = ctx.getBlockedRoads();
        for (Map.Entry<Road, List<TrackedVehicle>> entry : byRoad.entrySet()) {
            Road road = entry.getKey();
            List<TrackedVehicle> queue = entry.getValue();
            queue.sort(Comparator.comparingDouble(TrackedVehicle::getPositionOnRoad).reversed());

            Vehicle ahead = rearOfNextRoad(road, v0(queue), byRoad); // la tête de file regarde la route suivante
            for (TrackedVehicle tv : queue) {
                Vehicle v = tv.getVehicle();
                v.setLeader(ahead);                                    // qui est devant moi
                v.setSpeedFactor(ctx.getSpeedFactor(road));            // travaux ou route fermée
                v.reroute(rerouter, blocked);                          // contourner les routes bloquées
                prepareLight(v, road, ctx, blocked);                   // feu devant moi
                v.update(dt);
                ahead = v;
            }
        }
        vehicles.removeIf(TrackedVehicle::hasArrived);                 // arrivés : ils quittent la ville
    }

    private static Vehicle v0(List<TrackedVehicle> queue) {
        return queue.get(0).getVehicle();
    }

    /**
     * Le dernier véhicule de la route suivante, replacé dans le repère de la route actuelle
     * (position + longueur de la route). Sans lui, un véhicule qui passe la ligne ne verrait pas
     * celui qui vient de s'engager devant lui et lui rentrerait dedans.
     */
    private static Vehicle rearOfNextRoad(Road road, Vehicle head, Map<Road, List<TrackedVehicle>> byRoad) {
        List<Road> roads = head.getRoute().getRoads();
        int next = roads.indexOf(road) + 1;
        if (next <= 0 || next >= roads.size()) {
            return null;
        }
        List<TrackedVehicle> onNext = byRoad.get(roads.get(next));
        if (onNext == null || onNext.isEmpty()) {
            return null;
        }
        TrackedVehicle rear = onNext.get(onNext.size() - 1);
        return new Ghost(road.getLength() + rear.getPositionOnRoad(),
                rear.getVehicle().getLength(), rear.getVehicle().getSpeed());
    }

    /** Véhicule fantôme : représente, dans le repère de la route actuelle, un véhicule de la route suivante. */
    private static final class Ghost extends Vehicle {
        Ghost(double position, double length, double speed) {
            super(1, 1, 1, length);
            this.position = position;
            this.speed = speed;
        }
        @Override protected double computeAcceleration() { return 0; }
    }

    @Override
    public List<? extends VehicleView> getVehicles() {
        return Collections.unmodifiableList(vehicles);
    }

    /** Lit le feu de l'intersection devant le véhicule ; attend aussi si la route suivante est fermée. */
    private void prepareLight(Vehicle v, Road road, WorldContext ctx, Set<Road> blocked) {
        Intersection node = road.getTo();
        TrafficStrategy strategy = ctx.getStrategy(node);
        double distanceToStopLine = road.getLength() - v.getPosition();
        if (strategy != null) {
            v.setApproachDirection(node.getDirectionOf(road));
        }
        v.updateLight(strategy, distanceToStopLine);

        // Aucun chemin de contournement : le véhicule attend à la ligne comme à un feu rouge
        List<Road> roads = v.getRoute().getRoads();
        int next = roads.indexOf(road) + 1;
        if (next > 0 && next < roads.size() && blocked.contains(roads.get(next))) {
            v.setDistanceToRedLight(distanceToStopLine);
        }
    }

    private void spawn(double dt, WorldContext ctx) {
        spawner.setSpawnInterval(1.0 / (totalRate * ctx.getSpawnMultiplier()));
        Vehicle v = spawner.update(dt);
        if (v == null) {
            return;
        }
        // Les tirages suivants n'ont lieu que si un véhicule apparaît : ils ne dépendent pas des files
        int entryIndex = pickEntry(routeRandom.nextDouble() * weightSum);
        Intersection origin = borderNodes.get(entryIndex);
        int destIndex = routeRandom.nextInt(borderNodes.size());
        Intersection destination = borderNodes.get(destIndex);
        if (destination == origin) {
            destination = borderNodes.get((destIndex + 1) % borderNodes.size());
        }
        Route route = pathFinder.findRoute(origin, destination, ctx.getBlockedRoads());
        if (route == null || route.getRoads().isEmpty()) {
            return; // aucun chemin à cet instant (incident) : le véhicule n'entre pas
        }
        v.setRoute(route);
        v.setDestination(destination);
        vehicles.add(new TrackedVehicle("V" + (++counter), v));
    }

    /** Choisit une entrée au hasard, chacune selon son poids. */
    private int pickEntry(double pick) {
        double acc = 0;
        for (int i = 0; i < borderNodes.size(); i++) {
            acc += entryWeights.get(i);
            if (pick < acc) {
                return i;
            }
        }
        return borderNodes.size() - 1;
    }

    private static boolean isVertical(Road road) {
        return Math.abs(road.getTo().getY() - road.getFrom().getY())
                > Math.abs(road.getTo().getX() - road.getFrom().getX());
    }
}
