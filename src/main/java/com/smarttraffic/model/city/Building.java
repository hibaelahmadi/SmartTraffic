package com.smarttraffic.model.city;

/**
 * Un bâtiment de la ville. Il est surtout décoratif (affiché par P7),
 * mais son type permet par exemple de placer un hôpital pour les ambulances.
 * Position (x, y) = coin supérieur gauche, en mètres.
 */
public class Building {

    /** Les différents types de bâtiments. */
    public enum Type { HABITATION, BUREAU, COMMERCE, HOPITAL, ECOLE }

    private final String id;
    private final Type type;
    private final double x;
    private final double y;
    private final double width;
    private final double height;

    public Building(String id, Type type, double x, double y, double width, double height) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("L'id du bâtiment est obligatoire");
        }
        if (type == null) {
            throw new IllegalArgumentException("Le type du bâtiment " + id + " est obligatoire");
        }
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Les dimensions du bâtiment " + id + " doivent être positives");
        }
        this.id = id;
        this.type = type;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    public String getId() { return id; }
    public Type getType() { return type; }
    public double getX() { return x; }
    public double getY() { return y; }
    public double getWidth() { return width; }
    public double getHeight() { return height; }

    @Override
    public String toString() {
        return "Building " + id + " (" + type + ")";
    }
}