package com.smarttraffic.model.city;

/**
 * Une route à sens unique, qui va de l'intersection "from" vers "to"
 * (arête orientée du graphe). Une rue à double sens correspond à deux objets Road.
 */
public class Road {

    private final String id;
    private final Intersection from;
    private final Intersection to;
    private final int lanes;
    private final double maxSpeed; // en m/s
    private final double length;   // en mètres, calculée à partir des positions

    public Road(String id, Intersection from, Intersection to, int lanes, double maxSpeed) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("L'id de la route est obligatoire");
        }
        if (from == null || to == null) {
            throw new IllegalArgumentException("La route " + id + " doit avoir un départ et une arrivée");
        }
        if (from == to) {
            throw new IllegalArgumentException("La route " + id + " part et arrive au même endroit");
        }
        if (lanes < 1) {
            throw new IllegalArgumentException("La route " + id + " doit avoir au moins 1 voie");
        }
        if (maxSpeed <= 0) {
            throw new IllegalArgumentException("La vitesse max de " + id + " doit être positive");
        }
        this.id = id;
        this.from = from;
        this.to = to;
        this.lanes = lanes;
        this.maxSpeed = maxSpeed;
        this.length = Math.hypot(to.getX() - from.getX(), to.getY() - from.getY());
    }

    public String getId() { return id; }
    public Intersection getFrom() { return from; }
    public Intersection getTo() { return to; }
    public int getLanes() { return lanes; }
    public double getMaxSpeed() { return maxSpeed; }
    public double getLength() { return length; }

    @Override
    public String toString() {
        return "Road " + id + " (" + from.getId() + " -> " + to.getId() + ")";
    }
}