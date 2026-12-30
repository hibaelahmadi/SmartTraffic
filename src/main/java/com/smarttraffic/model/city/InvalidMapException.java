package com.smarttraffic.model.city;

/**
 * Exception lancée quand un fichier de carte est invalide :
 * ligne mal formée, nombre incorrect, intersection inconnue, identifiant en double...
 */
public class InvalidMapException extends Exception {

    private final int lineNumber; // 0 si l'erreur ne concerne pas une ligne précise

    /** Erreur générale (par exemple : fichier introuvable). */
    public InvalidMapException(String message, Throwable cause) {
        super(message, cause);
        this.lineNumber = 0;
    }

    /** Erreur sur une ligne précise du fichier. */
    public InvalidMapException(int lineNumber, String message) {
        super("Ligne " + lineNumber + " : " + message);
        this.lineNumber = lineNumber;
    }

    /** Erreur sur une ligne précise, causée par une autre exception. */
    public InvalidMapException(int lineNumber, String message, Throwable cause) {
        super("Ligne " + lineNumber + " : " + message, cause);
        this.lineNumber = lineNumber;
    }

    /** Numéro de la ligne fautive dans le fichier (0 si non applicable). */
    public int getLineNumber() {
        return lineNumber;
    }
}