package com.smarttraffic.common;

/**
 * Côté par lequel un véhicule arrive à une intersection.
 * Exemple : NORD = le véhicule arrive du nord.
 * Convention : l'axe Y est orienté vers le bas (comme en JavaFX),
 * donc le nord correspond aux y plus petits.
 */
public enum Direction {
    NORD, SUD, EST, OUEST
}
