package com.urbanexpansion.economy;

import com.urbanexpansion.city.City;
import com.urbanexpansion.city.CityId;
import com.urbanexpansion.city.CityManager;
import com.urbanexpansion.events.TreasuryChangedEvent;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.common.NeoForge;

import java.util.Optional;

/**
 * Einziger Ort, der die Stadtkasse ({@link City#treasuryBalance()}) bewegen darf. Fachmodule sollen
 * niemals selbst {@link City#recordIncome}/{@link City#recordExpense} aufrufen, sondern
 * ausschliesslich über {@link #deposit}/{@link #withdraw} — hier stecken die Business-Regeln
 * (Beträge müssen positiv sein, Ausgaben brauchen ausreichend Guthaben).
 */
public final class EconomyManager {

    private EconomyManager() {
    }

    public enum TransactionResult {
        SUCCESS,
        INSUFFICIENT_FUNDS,
        CITY_NOT_FOUND
    }

    /**
     * Verbucht eine Einnahme für die Stadtkasse.
     */
    public static TransactionResult deposit(MinecraftServer server, CityId cityId, long amount) {
        if (amount <= 0) {
            return TransactionResult.SUCCESS;
        }

        Optional<City> city = CityManager.byId(server, cityId);
        if (city.isEmpty()) {
            return TransactionResult.CITY_NOT_FOUND;
        }

        city.get().recordIncome(amount);
        CityManager.markDirty(server);
        NeoForge.EVENT_BUS.post(new TreasuryChangedEvent(cityId, amount, city.get().treasuryBalance()));
        return TransactionResult.SUCCESS;
    }

    /**
     * Verbucht eine Ausgabe, sofern die Stadtkasse ausreichend Guthaben hat.
     */
    public static TransactionResult withdraw(MinecraftServer server, CityId cityId, long amount) {
        if (amount <= 0) {
            return TransactionResult.SUCCESS;
        }

        Optional<City> city = CityManager.byId(server, cityId);
        if (city.isEmpty()) {
            return TransactionResult.CITY_NOT_FOUND;
        }
        if (city.get().treasuryBalance() < amount) {
            return TransactionResult.INSUFFICIENT_FUNDS;
        }

        city.get().recordExpense(amount);
        CityManager.markDirty(server);
        NeoForge.EVENT_BUS.post(new TreasuryChangedEvent(cityId, -amount, city.get().treasuryBalance()));
        return TransactionResult.SUCCESS;
    }
}
