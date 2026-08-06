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
    public static final CityConfig CITY;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        GENERAL = new General(builder);
        CITY = new CityConfig(builder);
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

    /**
     * Einstellungen zur Stadtgründung (Phase 1).
     */
    public static final class CityConfig {
        public final ModConfigSpec.LongValue startingCapital;
        public final ModConfigSpec.IntValue startAreaRadiusChunks;

        CityConfig(ModConfigSpec.Builder builder) {
            builder.comment("Einstellungen zur Stadtgründung").push("city");

            startingCapital = builder
                    .comment("Startkapital der Stadtkasse bei Stadtgründung.")
                    .defineInRange("startingCapital", 500L, 0L, Long.MAX_VALUE);

            startAreaRadiusChunks = builder
                    .comment("Radius (in Chunks) des kostenlosen Startgebiets um das Rathaus. " +
                            "1 ergibt ein 3x3-Chunk-Gebiet.")
                    .defineInRange("startAreaRadiusChunks", 1, 0, 16);

            builder.pop();
        }
    }
}
