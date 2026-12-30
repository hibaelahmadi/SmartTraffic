package com.smarttraffic.model.city;

/**
 * Un parking situé le long d'une route.
 * Un véhicule peut s'y garer s'il reste de la place, puis en ressortir.
 */
public class Parking {

    private final String id;
    private final Road road;
    private final double position; // distance en mètres depuis le début de la route
    private final int capacity;
    private int occupied;          // seul attribut modifiable

    public Parking(String id, Road road, double position, int capacity) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("L'id du parking est obligatoire");
        }
        if (road == null) {
            throw new IllegalArgumentException("Le parking " + id + " doit être sur une route");
        }
        if (position < 0 || position > road.getLength()) {
            throw new IllegalArgumentException(
                "La position du parking " + id + " doit être entre 0 et " + road.getLength());
        }
        if (capacity < 1) {
            throw new IllegalArgumentException("Le parking " + id + " doit avoir au moins 1 place");
        }
        this.id = id;
        this.road = road;
        this.position = position;
        this.capacity = capacity;
        this.occupied = 0;
    }

    public String getId() { return id; }
    public Road getRoad() { return road; }
    public double getPosition() { return position; }
    public int getCapacity() { return capacity; }
    public int getOccupied() { return occupied; }
    public int getFreeSpaces() { return capacity - occupied; }
    public boolean isFull() { return occupied >= capacity; }

    /**
     * Un véhicule se gare.
     * @throws IllegalStateException si le parking est plein
     */
    public void park() {
        if (isFull()) {
            throw new IllegalStateException("Le parking " + id + " est plein");
        }
        occupied++;
    }

    /**
     * Un véhicule sort du parking.
     * @throws IllegalStateException si le parking est vide
     */
    public void leave() {
        if (occupied == 0) {
            throw new IllegalStateException("Le parking " + id + " est vide");
        }
        occupied--;
    }

    @Override
    public String toString() {
        return "Parking " + id + " (" + occupied + "/" + capacity + ")";
    }
}