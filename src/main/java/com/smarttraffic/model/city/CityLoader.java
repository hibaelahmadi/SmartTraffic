package com.smarttraffic.model.city;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

/**
 * Charge une ville depuis un fichier texte, pour ne pas coder la carte en dur.
 *
 * <p>Format : une instruction par ligne, les valeurs séparées par des espaces.
 * Les lignes vides et celles qui commencent par # sont ignorées.</p>
 * <pre>
 * CITY &lt;nom&gt;                                   (obligatoire, en premier)
 * INTERSECTION &lt;id&gt; &lt;x&gt; &lt;y&gt;                     (position en mètres)
 * ROAD &lt;id&gt; &lt;de&gt; &lt;vers&gt; &lt;voies&gt; &lt;km/h&gt;          (sens unique)
 * STREET &lt;id&gt; &lt;a&gt; &lt;b&gt; &lt;voies&gt; &lt;km/h&gt;           (double sens : crée id_a_b et id_b_a)
 * BUILDING &lt;id&gt; &lt;TYPE&gt; &lt;x&gt; &lt;y&gt; &lt;largeur&gt; &lt;hauteur&gt;
 * PARKING &lt;id&gt; &lt;idRoute&gt; &lt;position&gt; &lt;capacité&gt;
 * </pre>
 */
public final class CityLoader {

    private CityLoader() { } // classe utilitaire : pas d'instance

    /** Charge une ville depuis un fichier du disque. */
    public static City load(Path path) throws InvalidMapException {
        List<String> lines;
        try {
            lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new InvalidMapException("Impossible de lire le fichier " + path, e);
        }
        return parse(lines);
    }

    /**
     * Charge une ville depuis les ressources du projet (dossier src/main/resources).
     * Exemple : loadResource("/maps/grille3x3.txt")
     */
    public static City loadResource(String resourcePath) throws InvalidMapException {
        InputStream in = CityLoader.class.getResourceAsStream(resourcePath);
        if (in == null) {
            throw new InvalidMapException("Ressource introuvable : " + resourcePath, null);
        }
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(in, StandardCharsets.UTF_8))) {
            return parse(reader.lines().toList());
        } catch (IOException e) {
            throw new InvalidMapException("Impossible de lire la ressource " + resourcePath, e);
        }
    }

    /** Construit une ville à partir des lignes d'un fichier de carte. */
    public static City parse(List<String> lines) throws InvalidMapException {
        City city = null;

        for (int i = 0; i < lines.size(); i++) {
            int ln = i + 1; // numéro de ligne (commence à 1)
            String line = lines.get(i).trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] parts = line.split("\\s+");
            String keyword = parts[0].toUpperCase();

            // CITY doit être la première instruction
            if (keyword.equals("CITY")) {
                if (city != null) {
                    throw new InvalidMapException(ln, "CITY ne peut apparaître qu'une fois, au début");
                }
                if (parts.length < 2) {
                    throw new InvalidMapException(ln, "syntaxe attendue : CITY <nom>");
                }
                city = new City(line.substring(parts[0].length()).trim()); // le nom peut contenir des espaces
                continue;
            }
            if (city == null) {
                throw new InvalidMapException(ln, "le fichier doit commencer par CITY <nom>");
            }

            try {
                switch (keyword) {
                    case "INTERSECTION" -> {
                        expectArgs(parts, 4, ln, "INTERSECTION <id> <x> <y>");
                        city.addIntersection(parts[1], toDouble(parts[2], ln), toDouble(parts[3], ln));
                    }
                    case "ROAD" -> {
                        expectArgs(parts, 6, ln, "ROAD <id> <de> <vers> <voies> <km/h>");
                        city.addRoad(parts[1], parts[2], parts[3],
                                toInt(parts[4], ln), kmhToMs(toDouble(parts[5], ln)));
                    }
                    case "STREET" -> {
                        expectArgs(parts, 6, ln, "STREET <id> <a> <b> <voies> <km/h>");
                        city.addTwoWayRoad(parts[1], parts[2], parts[3],
                                toInt(parts[4], ln), kmhToMs(toDouble(parts[5], ln)));
                    }
                    case "BUILDING" -> {
                        expectArgs(parts, 7, ln, "BUILDING <id> <TYPE> <x> <y> <largeur> <hauteur>");
                        city.addBuilding(parts[1], toBuildingType(parts[2], ln),
                                toDouble(parts[3], ln), toDouble(parts[4], ln),
                                toDouble(parts[5], ln), toDouble(parts[6], ln));
                    }
                    case "PARKING" -> {
                        expectArgs(parts, 5, ln, "PARKING <id> <idRoute> <position> <capacité>");
                        city.addParking(parts[1], parts[2], toDouble(parts[3], ln), toInt(parts[4], ln));
                    }
                    default -> throw new InvalidMapException(ln, "instruction inconnue : " + parts[0]);
                }
            } catch (IllegalArgumentException e) {
                // Erreur détectée par City, Road, Building ou Parking (doublon, id inconnu, valeur invalide...)
                throw new InvalidMapException(ln, e.getMessage(), e);
            }
        }

        if (city == null || city.getIntersections().isEmpty()) {
            throw new InvalidMapException("La carte ne contient aucune intersection", null);
        }
        return city;
    }

    // ---------- Méthodes utilitaires privées ----------

    private static void expectArgs(String[] parts, int expected, int ln, String syntax)
            throws InvalidMapException {
        if (parts.length != expected) {
            throw new InvalidMapException(ln, "syntaxe attendue : " + syntax);
        }
    }

    private static double toDouble(String s, int ln) throws InvalidMapException {
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            throw new InvalidMapException(ln, "nombre invalide : " + s, e);
        }
    }

    private static int toInt(String s, int ln) throws InvalidMapException {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            throw new InvalidMapException(ln, "nombre entier invalide : " + s, e);
        }
    }

    private static Building.Type toBuildingType(String s, int ln) throws InvalidMapException {
        try {
            return Building.Type.valueOf(s.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidMapException(ln, "type de bâtiment inconnu : " + s
                    + " (attendu : " + Arrays.toString(Building.Type.values()) + ")", e);
        }
    }

    private static double kmhToMs(double kmh) {
        return kmh / 3.6;
    }
}