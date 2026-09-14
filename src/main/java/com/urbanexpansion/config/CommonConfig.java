package com.urbanexpansion.config;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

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
    public static final LandConfig LAND;
    public static final LandValueConfig LAND_VALUE;
    public static final TaxConfig TAX;
    public static final FinanceConfig FINANCE;
    public static final InfrastructureConfig INFRASTRUCTURE;
    public static final EfficiencyConfig EFFICIENCY;
    public static final CitizensConfig CITIZENS;
    public static final HappinessConfig HAPPINESS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        GENERAL = new General(builder);
        CITY = new CityConfig(builder);
        LAND = new LandConfig(builder);
        LAND_VALUE = new LandValueConfig(builder);
        TAX = new TaxConfig(builder);
        FINANCE = new FinanceConfig(builder);
        INFRASTRUCTURE = new InfrastructureConfig(builder);
        EFFICIENCY = new EfficiencyConfig(builder);
        CITIZENS = new CitizensConfig(builder);
        HAPPINESS = new HappinessConfig(builder);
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
     * Einstellungen zur Stadtgründung (Phase 1) und zum kostenlosen Gründungsgebiet
     * (9x9-Chunks/3x3-Chunk-Plots-Umstellung). Breite/Höhe sollten ein ungerades Vielfaches von
     * {@link #plotSizeChunks} sein, damit das Rathaus mittig im Zentrums-Plot liegt (Default
     * 9x9 mit Plotgröße 3 ergibt exakt 3x3 = 9 Plots, Rathaus-Chunk mittig im Zentrums-Plot).
     */
    public static final class CityConfig {
        public final ModConfigSpec.LongValue startingCapital;
        public final ModConfigSpec.IntValue startingAreaWidthChunks;
        public final ModConfigSpec.IntValue startingAreaHeightChunks;
        public final ModConfigSpec.IntValue plotSizeChunks;

        CityConfig(ModConfigSpec.Builder builder) {
            builder.comment("Einstellungen zur Stadtgründung").push("city");

            startingCapital = builder
                    .comment("Startkapital der Stadtkasse bei Stadtgründung.")
                    .defineInRange("startingCapital", 500L, 0L, Long.MAX_VALUE);

            startingAreaWidthChunks = builder
                    .comment("Breite (in Chunks) des kostenlosen Gründungsgebiets um das Rathaus. Sollte ein " +
                            "ungerades Vielfaches von plotSizeChunks sein.")
                    .defineInRange("startingAreaWidthChunks", 9, 1, 999);

            startingAreaHeightChunks = builder
                    .comment("Höhe (in Chunks) des kostenlosen Gründungsgebiets um das Rathaus. Sollte ein " +
                            "ungerades Vielfaches von plotSizeChunks sein.")
                    .defineInRange("startingAreaHeightChunks", 9, 1, 999);

            plotSizeChunks = builder
                    .comment("Kantenlänge (in Chunks) einer Stadtparzelle (Plot). Die kaufbare/verwaltete " +
                            "Grundstückseinheit ist der Plot, nicht der einzelne Chunk.")
                    .defineInRange("plotSizeChunks", 3, 1, 32);

            builder.pop();
        }
    }

    /**
     * Einstellungen zum Grundstückssystem (Phase 2).
     */
    public static final class LandConfig {
        public final ModConfigSpec.IntValue maxPlotsPerCity;
        public final ModConfigSpec.IntValue plotsPerTownHallLevel;
        public final ModConfigSpec.DoubleValue sellRefundShare;
        public final ModConfigSpec.IntValue mapViewRadiusChunks;

        LandConfig(ModConfigSpec.Builder builder) {
            builder.comment("Einstellungen zum Grundstückssystem").push("land");

            maxPlotsPerCity = builder
                    .comment("Maximale Anzahl an Plots (a 3x3 Chunks, inkl. Gründungsgebiet), die eine Stadt bei " +
                            "Rathaus-Level 1 besitzen darf (siehe plotsPerTownHallLevel für den Bonus höherer Level).")
                    .defineInRange("maxPlotsPerCity", 30, 1, Integer.MAX_VALUE);

            plotsPerTownHallLevel = builder
                    .comment("Zusätzliche Plots, die eine Stadt je Rathaus-Level oberhalb von Level 1 besitzen " +
                            "darf (CLAUDE.md: Plotlimit kann optional vom Rathaus-Level abhängen). 0 deaktiviert " +
                            "die Abhängigkeit — dann gilt ausschliesslich maxPlotsPerCity.")
                    .defineInRange("plotsPerTownHallLevel", 5, 0, 1000);

            sellRefundShare = builder
                    .comment("Anteil (0.0-1.0) des ursprünglichen Kaufpreises, der beim Verkauf eines Plots " +
                            "zurückerstattet wird. Verhindert verlustfreies Kauf/Verkauf-Hin-und-Her.")
                    .defineInRange("sellRefundShare", 0.5, 0.0, 1.0);

            mapViewRadiusChunks = builder
                    .comment("Zusätzlicher Rand (in Chunks) über die Stadt hinaus, den die interaktive Grundstückskarte " +
                            "abdeckt (frei pan-/zoombar innerhalb dieses Bereichs, siehe WindowPlotsPage). Rein " +
                            "kartografischer Wert, kein Balance-Wert — beeinflusst weder Preis noch Kaufbarkeit.")
                    .defineInRange("mapViewRadiusChunks", 12, 1, 200);

            builder.pop();
        }
    }

    /**
     * Einstellungen zum Land Value (Phase 3). Der Grundstückspreis eines Chunks ergibt sich aus
     * seinen Land-Value-Punkten (siehe {@code LandValueCalculator}) multipliziert mit
     * {@link #coinsPerLandValuePoint}, mindestens aber {@link #minPrice}.
     */
    public static final class LandValueConfig {
        public final ModConfigSpec.IntValue waterWeight;
        public final ModConfigSpec.IntValue forestWeight;
        public final ModConfigSpec.IntValue heightWeight;
        public final ModConfigSpec.IntValue distanceWeight;
        public final ModConfigSpec.IntValue roadWeight;
        public final ModConfigSpec.IntValue idealHeight;
        public final ModConfigSpec.IntValue heightTolerance;
        public final ModConfigSpec.IntValue maxDistanceChunks;
        public final ModConfigSpec.LongValue coinsPerLandValuePoint;
        public final ModConfigSpec.LongValue minPrice;
        public final ModConfigSpec.IntValue refreshIntervalTicks;

        LandValueConfig(ModConfigSpec.Builder builder) {
            builder.comment("Einstellungen zum Land Value (beeinflusst den Grundstückspreis)").push("landValue");

            waterWeight = builder
                    .comment("Maximale Land-Value-Punkte für Wasser im Chunk.")
                    .defineInRange("waterWeight", 20, 0, 1000);
            forestWeight = builder
                    .comment("Maximale Land-Value-Punkte für Wald im Chunk.")
                    .defineInRange("forestWeight", 15, 0, 1000);
            heightWeight = builder
                    .comment("Maximale Land-Value-Punkte für eine ideale Geländehöhe.")
                    .defineInRange("heightWeight", 15, 0, 1000);
            distanceWeight = builder
                    .comment("Maximale Land-Value-Punkte für Nähe zum Rathaus.")
                    .defineInRange("distanceWeight", 50, 0, 1000);
            roadWeight = builder
                    .comment("Land-Value-Punkte, wenn der Chunk Zugang zu einer Straße hat (config: " +
                            "infrastructure.roadBlocks). 0 deaktiviert den Straßeneinfluss auf den Preis.")
                    .defineInRange("roadWeight", 20, 0, 1000);

            idealHeight = builder
                    .comment("Geländehöhe (Y), die den vollen Höhen-Punktwert ergibt.")
                    .defineInRange("idealHeight", 70, -64, 320);
            heightTolerance = builder
                    .comment("Wie viele Blöcke Abweichung von idealHeight bis der Höhen-Punktwert auf 0 sinkt.")
                    .defineInRange("heightTolerance", 25, 1, 320);

            maxDistanceChunks = builder
                    .comment("Entfernung (in Chunks) vom Rathaus, ab der der Distanz-Punktwert 0 ist.")
                    .defineInRange("maxDistanceChunks", 20, 1, 1000);

            coinsPerLandValuePoint = builder
                    .comment("Münzen Grundstückspreis pro Land-Value-Punkt.")
                    .defineInRange("coinsPerLandValuePoint", 10L, 0L, Long.MAX_VALUE);
            minPrice = builder
                    .comment("Mindestpreis eines Chunks, unabhängig vom Land Value.")
                    .defineInRange("minPrice", 50L, 0L, Long.MAX_VALUE);

            refreshIntervalTicks = builder
                    .comment("Intervall (Ticks), in dem der gespeicherte Land Value jedes Plots anhand des " +
                            "aktuellen Geländes neu berechnet wird (siehe LandValueRefreshManager) — ohne das " +
                            "würde der einmalig bei Kauf/Gründung berechnete Wert dauerhaft veralten.")
                    .defineInRange("refreshIntervalTicks", 24000, 200, Integer.MAX_VALUE);

            builder.pop();
        }
    }

    /**
     * Einstellungen zu Steuern (Phase 5). Bürgerkonten/Unternehmen existieren noch nicht (Phasen
     * 9/10), daher dienen Bürgeranzahl und Gebäude-Level als Bemessungsgrundlage für Einkommens-
     * bzw. Gewerbesteuer, siehe {@code TaxManager}.
     */
    public static final class TaxConfig {
        public final ModConfigSpec.DoubleValue landValueTaxRate;
        public final ModConfigSpec.LongValue incomeTaxPerCitizen;
        public final ModConfigSpec.LongValue businessTaxPerBuildingLevel;
        public final ModConfigSpec.IntValue collectionIntervalTicks;

        TaxConfig(ModConfigSpec.Builder builder) {
            builder.comment("Einstellungen zu Steuern").push("tax");

            landValueTaxRate = builder
                    .comment("Grundsteuersatz: Anteil (0.0-1.0) der Land-Value-Summe aller Grundstücke einer Stadt, der pro Einzug als Grundsteuer eingenommen wird.")
                    .defineInRange("landValueTaxRate", 0.05, 0.0, 1.0);

            incomeTaxPerCitizen = builder
                    .comment("Einkommenssteuer pro Bürger und Einzug (Münzen).")
                    .defineInRange("incomeTaxPerCitizen", 2L, 0L, Long.MAX_VALUE);

            businessTaxPerBuildingLevel = builder
                    .comment("Gewerbesteuer pro Gebäude-Level (Summe aller Gebäude außer dem Rathaus) und Einzug (Münzen).")
                    .defineInRange("businessTaxPerBuildingLevel", 3L, 0L, Long.MAX_VALUE);

            collectionIntervalTicks = builder
                    .comment("Wie oft (in Ticks) Steuern eingezogen werden. 24000 Ticks entsprechen einem Minecraft-Tag.")
                    .defineInRange("collectionIntervalTicks", 24000, 200, Integer.MAX_VALUE);

            builder.pop();
        }
    }

    /**
     * Einstellungen zur Bank (Phase 6): Kredite, Zinsen. Siehe {@code LoanManager}.
     */
    public static final class FinanceConfig {
        public final ModConfigSpec.DoubleValue interestRate;
        public final ModConfigSpec.LongValue maxLoanAmount;
        public final ModConfigSpec.IntValue interestIntervalTicks;

        FinanceConfig(ModConfigSpec.Builder builder) {
            builder.comment("Einstellungen zur Bank").push("finance");

            interestRate = builder
                    .comment("Kreditzinsen: Anteil (0.0-1.0), um den die Restschuld eines Kredits pro Zins-Intervall wächst (Zinseszins).")
                    .defineInRange("interestRate", 0.02, 0.0, 1.0);

            maxLoanAmount = builder
                    .comment("Maximale Kredithöhe pro Kredit.")
                    .defineInRange("maxLoanAmount", 5000L, 0L, Long.MAX_VALUE);

            interestIntervalTicks = builder
                    .comment("Wie oft (in Ticks) Zinsen auf laufende Kredite aufgeschlagen werden. 24000 Ticks entsprechen einem Minecraft-Tag.")
                    .defineInRange("interestIntervalTicks", 24000, 200, Integer.MAX_VALUE);

            builder.pop();
        }
    }

    /**
     * Einstellungen zur Infrastruktur (Phase 7): Straßen als Versorgungsnetz für Wasser/Strom.
     * Siehe {@code SupplyCalculator}/{@code InfrastructureManager}.
     */
    public static final class InfrastructureConfig {
        public final ModConfigSpec.ConfigValue<List<? extends String>> roadBlocks;

        InfrastructureConfig(ModConfigSpec.Builder builder) {
            builder.comment("Einstellungen zur Infrastruktur").push("infrastructure");

            roadBlocks = builder
                    .comment("Blöcke, die als Straße zählen (Ressourcen-IDs).")
                    .defineList("roadBlocks", List.of("minecraft:dirt_path"), () -> "minecraft:dirt_path", InfrastructureConfig::isValidBlock);

            builder.pop();
        }

        private static boolean isValidBlock(Object obj) {
            return obj instanceof String blockId && BuiltInRegistries.BLOCK.containsKey(ResourceLocation.parse(blockId));
        }
    }

    /**
     * Einstellungen zur Gebäude-Effizienz (Phase 8). Fehlende Infrastruktur deaktiviert Gebäude
     * nie, sondern reduziert nur die Effizienz (siehe CLAUDE.md), additiv über
     * {@code EfficiencyCalculator}.
     */
    public static final class EfficiencyConfig {
        public final ModConfigSpec.IntValue roadPenalty;
        public final ModConfigSpec.IntValue waterPenalty;
        public final ModConfigSpec.IntValue powerPenalty;
        public final ModConfigSpec.IntValue maxHappinessPenalty;

        EfficiencyConfig(ModConfigSpec.Builder builder) {
            builder.comment("Einstellungen zur Gebäude-Effizienz").push("efficiency");

            roadPenalty = builder
                    .comment("Effizienz-Abzug (Prozentpunkte) ohne Straßenanbindung.")
                    .defineInRange("roadPenalty", 20, 0, 100);
            waterPenalty = builder
                    .comment("Effizienz-Abzug (Prozentpunkte) ohne Wasser.")
                    .defineInRange("waterPenalty", 15, 0, 100);
            powerPenalty = builder
                    .comment("Effizienz-Abzug (Prozentpunkte) ohne Strom.")
                    .defineInRange("powerPenalty", 25, 0, 100);
            maxHappinessPenalty = builder
                    .comment("Maximaler Effizienz-Abzug (Prozentpunkte) bei minimaler Zufriedenheit.")
                    .defineInRange("maxHappinessPenalty", 20, 0, 100);

            builder.pop();
        }
    }

    /**
     * Einstellungen zur Bürgerwirtschaft (Phase 9) und zu Unternehmen (Phase 10, siehe
     * {@code BusinessCycleManager}). Beschäftigte Bürger bekommen periodisch Lohn aus der
     * Stadtkasse ({@code WageManager}); zusätzlich generieren besetzte Arbeitsgebäude eigene
     * Einnahmen, wovon ein Teil als Bonuslohn an die Mitarbeiter geht.
     */
    public static final class CitizensConfig {
        public final ModConfigSpec.LongValue wagePerEmployedCitizen;
        public final ModConfigSpec.IntValue wageIntervalTicks;
        public final ModConfigSpec.LongValue revenuePerBuildingLevel;
        public final ModConfigSpec.DoubleValue employeeWageShare;
        public final ModConfigSpec.IntValue businessRevenueIntervalTicks;

        CitizensConfig(ModConfigSpec.Builder builder) {
            builder.comment("Einstellungen zur Bürgerwirtschaft").push("citizens");

            wagePerEmployedCitizen = builder
                    .comment("Lohn pro beschäftigtem Bürger und Zyklus (Münzen), gezahlt aus der Stadtkasse.")
                    .defineInRange("wagePerEmployedCitizen", 5L, 0L, Long.MAX_VALUE);

            wageIntervalTicks = builder
                    .comment("Wie oft (in Ticks) Löhne ausgezahlt werden. 24000 Ticks entsprechen einem Minecraft-Tag.")
                    .defineInRange("wageIntervalTicks", 24000, 200, Integer.MAX_VALUE);

            revenuePerBuildingLevel = builder
                    .comment("Brutto-Einnahmen eines Unternehmens pro Gebäude-Level und Zyklus (Münzen), vor Effizienz-Skalierung.")
                    .defineInRange("revenuePerBuildingLevel", 10L, 0L, Long.MAX_VALUE);

            employeeWageShare = builder
                    .comment("Anteil (0.0-1.0) der Unternehmenseinnahmen, der als Bonuslohn an Mitarbeiter geht; der Rest bleibt Unternehmensgewinn.")
                    .defineInRange("employeeWageShare", 0.5, 0.0, 1.0);

            businessRevenueIntervalTicks = builder
                    .comment("Wie oft (in Ticks) Unternehmen Einnahmen generieren. 24000 Ticks entsprechen einem Minecraft-Tag.")
                    .defineInRange("businessRevenueIntervalTicks", 24000, 200, Integer.MAX_VALUE);

            builder.pop();
        }
    }

    /**
     * Einstellungen zum Zufriedenheitssystem: Land Value und Steuern wirken sich über einen
     * eigenen MineColonies-Happiness-Modifier auf die Bürgerzufriedenheit aus (siehe
     * {@code com.urbanexpansion.citizens.HappinessManager}), was wiederum in die bestehende
     * Effizienzberechnung (Phase 8) und MineColonies' eigenes Bevölkerungswachstum einfließt.
     */
    public static final class HappinessConfig {
        public final ModConfigSpec.DoubleValue landValueInfluence;
        public final ModConfigSpec.DoubleValue taxInfluence;
        public final ModConfigSpec.DoubleValue referenceMaxTaxRate;
        public final ModConfigSpec.DoubleValue modifierWeight;
        public final ModConfigSpec.IntValue updateIntervalTicks;

        HappinessConfig(ModConfigSpec.Builder builder) {
            builder.comment("Einstellungen zum Zufriedenheitssystem").push("happiness");

            landValueInfluence = builder
                    .comment("Relatives Gewicht des durchschnittlichen Land Value der Stadt am Zufriedenheitsfaktor.")
                    .defineInRange("landValueInfluence", 1.0, 0.0, 10.0);

            taxInfluence = builder
                    .comment("Relatives Gewicht der Steuerlast am Zufriedenheitsfaktor.")
                    .defineInRange("taxInfluence", 1.0, 0.0, 10.0);

            referenceMaxTaxRate = builder
                    .comment("Grundsteuersatz, ab dem die Steuerwirkung auf die Zufriedenheit voll durchschlägt.")
                    .defineInRange("referenceMaxTaxRate", 0.2, 0.0001, 1.0);

            modifierWeight = builder
                    .comment("Gewicht unseres Zufriedenheitsfaktors gegenüber MineColonies' eigenen Modifiern (deren Werte liegen etwa zwischen 1.0 und 4.0).")
                    .defineInRange("modifierWeight", 2.0, 0.0, 10.0);

            updateIntervalTicks = builder
                    .comment("Wie oft (in Ticks) der Zufriedenheitsfaktor neu berechnet wird. 24000 Ticks entsprechen einem Minecraft-Tag.")
                    .defineInRange("updateIntervalTicks", 24000, 200, Integer.MAX_VALUE);

            builder.pop();
        }
    }
}
