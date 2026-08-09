package com.urbanexpansion.citizens;

/**
 * Berechnet den Zufriedenheitsfaktor, den {@code HappinessManager} als MineColonies-Happiness-
 * Modifier einspeist (Land Value und Steuern → Zufriedenheit, siehe CLAUDE.md "Land Value
 * beeinflusst: ... Zufriedenheit"). Pure Funktion ohne Welt-/Config-Zugriff (nimmt bereits
 * aufgelöste Werte entgegen, siehe {@code LandValueCalculator#score} für das gleiche Muster),
 * daher unabhängig testbar.
 */
public final class HappinessCalculator {

    private HappinessCalculator() {
    }

    /**
     * @param landValueFraction durchschnittlicher Land-Value-Score der Stadtgrundstücke relativ
     *                          zum maximal möglichen Score (0.0–1.0). Höher = zufriedener.
     * @param taxBurdenFraction aktueller Grundsteuersatz relativ zu einem konfigurierten
     *                          Referenz-Höchstsatz (0.0–1.0, wird intern geklammert). Höher =
     *                          unzufriedener.
     * @param landValueInfluence relatives Gewicht von {@code landValueFraction}.
     * @param taxInfluence       relatives Gewicht von {@code taxBurdenFraction}.
     * @return Zufriedenheitsfaktor im Bereich [0.5, 1.5] — 1.0 ist neutral, passend zu
     *         MineColonies' eigener Modifier-Konvention ("Wert über 1 positiv, unter 1 negativ").
     */
    public static double factor(double landValueFraction, double taxBurdenFraction,
                                 double landValueInfluence, double taxInfluence) {
        double landValueComponent = clamp01(landValueFraction);
        double taxComponent = clamp01(1.0 - taxBurdenFraction);

        double totalInfluence = landValueInfluence + taxInfluence;
        if (totalInfluence <= 0.0) {
            return 1.0;
        }

        double blended = (landValueComponent * landValueInfluence + taxComponent * taxInfluence) / totalInfluence;
        return 0.5 + blended;
    }

    private static double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }
}
