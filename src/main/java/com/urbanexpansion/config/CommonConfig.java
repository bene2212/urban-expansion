package com.urbanexpansion.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Zentrale Konfiguration von Urban Expansion.
 *
 * <p>Fast alle Spielwerte (Startkapital, Grundstückspreise, Steuersätze, ...) sollen laut
 * Projektvorgabe konfigurierbar sein statt im Code verankert zu werden. Damit jedes Fachmodul
 * seine Werte trotzdem gekapselt definieren kann, bekommt jedes Modul eine eigene statische
 * Sektion in dieser Klasse (siehe {@link General} als Vorlage). Die eigentlichen Werte für ein
 * Modul werden erst eingeführt, sobald das jeweilige Modul implementiert wird.</p>
 */
public final class CommonConfig {

    public static final ModConfigSpec SPEC;
    public static final General GENERAL;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        GENERAL = new General(builder);
        SPEC = builder.build();
    }

    private CommonConfig() {
    }

    /**
     * Allgemeine, modulübergreifende Einstellungen.
     */
    public static final class General {
        public final ModConfigSpec.BooleanValue debugLogging;

        General(ModConfigSpec.Builder builder) {
            builder.comment("Allgemeine Einstellungen").push("general");

            debugLogging = builder
                    .comment("Aktiviert zusätzliches Debug-Logging für Urban Expansion.")
                    .define("debugLogging", false);

            builder.pop();
        }
    }
}
