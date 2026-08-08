package com.urbanexpansion.citizens;

import com.urbanexpansion.city.CityId;
import com.urbanexpansion.save.SavedDataAccess;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Einziger Ort, der die Geldbörse eines Bürgers bewegen darf — gleiches Muster wie
 * {@code com.urbanexpansion.economy.EconomyManager} (Phase 4), nur pro Bürger statt pro Stadt.
 * Fachmodule sollen nie selbst {@link Citizen#recordIncome}/{@link Citizen#recordExpense}
 * aufrufen.
 *
 * <p>Postet bewusst keine Events pro Transaktion: anders als Stadt-Transaktionen (wenige pro
 * Server-Tick) könnten Bürger-Lohnzahlungen sehr häufig auftreten (ein Ereignis pro Bürger und
 * Zyklus) — gleiche Abwägung wie beim ereignislosen Zinsauflauf in
 * {@code com.urbanexpansion.finance.LoanManager} (Phase 6).</p>
 */
public final class CitizenEconomyManager {

    private static final String DATA_ID = "urbanexpansion_citizens";
    private static final SavedData.Factory<CitizenSavedData> FACTORY =
            new SavedData.Factory<>(CitizenSavedData::create, CitizenSavedData::load);

    private CitizenEconomyManager() {
    }

    public enum TransactionResult {
        SUCCESS,
        INSUFFICIENT_FUNDS,
        CITIZEN_NOT_FOUND
    }

    public static Optional<Citizen> walletOf(MinecraftServer server, CitizenId id) {
        return Optional.ofNullable(data(server).citizens().get(id));
    }

    public static Set<Citizen> walletsOf(MinecraftServer server, CityId cityId) {
        Set<Citizen> result = new LinkedHashSet<>();
        for (Citizen citizen : data(server).citizens().values()) {
            if (citizen.id().cityId().equals(cityId)) {
                result.add(citizen);
            }
        }
        return result;
    }

    /**
     * Legt eine Geldbörse mit Saldo 0 an, falls noch keine existiert (idempotent). Wird vom
     * {@link CitizenLifecycleListener} bei Bürger-Zugang aufgerufen.
     */
    public static Citizen getOrCreate(MinecraftServer server, CitizenId id, String name) {
        Citizen existing = data(server).citizens().get(id);
        if (existing != null) {
            return existing;
        }

        Citizen citizen = new Citizen(id, name, 0L, 0L, 0L);
        data(server).citizens().put(id, citizen);
        data(server).setDirty();
        return citizen;
    }

    /**
     * Entfernt die Geldbörse eines ausgeschiedenen Bürgers.
     */
    public static void remove(MinecraftServer server, CitizenId id) {
        if (data(server).citizens().remove(id) != null) {
            data(server).setDirty();
        }
    }

    public static TransactionResult deposit(MinecraftServer server, CitizenId id, long amount) {
        if (amount <= 0) {
            return TransactionResult.SUCCESS;
        }

        Citizen citizen = data(server).citizens().get(id);
        if (citizen == null) {
            return TransactionResult.CITIZEN_NOT_FOUND;
        }

        citizen.recordIncome(amount);
        data(server).setDirty();
        return TransactionResult.SUCCESS;
    }

    public static TransactionResult withdraw(MinecraftServer server, CitizenId id, long amount) {
        if (amount <= 0) {
            return TransactionResult.SUCCESS;
        }

        Citizen citizen = data(server).citizens().get(id);
        if (citizen == null) {
            return TransactionResult.CITIZEN_NOT_FOUND;
        }
        if (citizen.balance() < amount) {
            return TransactionResult.INSUFFICIENT_FUNDS;
        }

        citizen.recordExpense(amount);
        data(server).setDirty();
        return TransactionResult.SUCCESS;
    }

    private static CitizenSavedData data(MinecraftServer server) {
        ServerLevel level = SavedDataAccess.globalLevel(server);
        return SavedDataAccess.get(level, FACTORY, DATA_ID);
    }
}
