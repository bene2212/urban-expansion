package com.urbanexpansion.land;

/**
 * Status einer Stadtparzelle (Plot). Bewusst ein einfaches Enum ohne weitere Struktur, damit es
 * später trivial um {@code PURCHASED}, {@code DEVELOPING}, {@code DEVELOPED} erweitert werden
 * kann, sobald die zugehörigen Systeme (Zonen, Bebauungsstufen) existieren.
 */
public enum PlotStatus {
    /** Teil des kostenlosen Gründungsgebiets, automatisch im Besitz der Stadt. */
    STARTING_CITY,
    /** Ausserhalb des Gründungsgebiets, noch nicht gekauft, aber kaufbar. */
    AVAILABLE,
    /** Ausserhalb des Gründungsgebiets, bereits gekauft. */
    OWNED
}
