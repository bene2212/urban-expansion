package com.urbanexpansion.finance;

import com.urbanexpansion.city.CityId;
import com.urbanexpansion.config.CommonConfig;
import com.urbanexpansion.economy.EconomyManager;
import com.urbanexpansion.events.LoanRepaidEvent;
import com.urbanexpansion.events.LoanTakenEvent;
import com.urbanexpansion.save.SavedDataAccess;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.Optional;

/**
 * Fassade für Kredite. Zieht Auszahlung und Rückzahlung ausschliesslich über
 * {@link EconomyManager#deposit}/{@link EconomyManager#withdraw}, statt die Stadtkasse selbst zu
 * mutieren — {@link EconomyManager} bleibt der einzige Ort, der die Kasse bewegt (siehe Phase 4).
 */
public final class LoanManager {

    private static final String DATA_ID = "urbanexpansion_loans";
    private static final SavedData.Factory<LoanSavedData> FACTORY =
            new SavedData.Factory<>(LoanSavedData::create, LoanSavedData::load);

    private LoanManager() {
    }

    public enum TakeLoanResult {
        SUCCESS,
        ALREADY_HAS_LOAN,
        EXCEEDS_MAX_AMOUNT
    }

    public enum RepayResult {
        SUCCESS,
        NO_ACTIVE_LOAN,
        INSUFFICIENT_FUNDS
    }

    public static Optional<Loan> activeLoanOf(MinecraftServer server, CityId cityId) {
        return Optional.ofNullable(data(server).loans().get(cityId));
    }

    /**
     * Nimmt einen neuen Kredit auf, sofern die Stadt noch keinen laufenden Kredit hat und der
     * Betrag {@link CommonConfig.FinanceConfig#maxLoanAmount} nicht überschreitet. Zahlt den
     * Betrag über {@link EconomyManager#deposit} auf die Stadtkasse aus.
     */
    public static TakeLoanResult takeLoan(MinecraftServer server, CityId cityId, long amount) {
        if (activeLoanOf(server, cityId).isPresent()) {
            return TakeLoanResult.ALREADY_HAS_LOAN;
        }
        if (amount <= 0 || amount > CommonConfig.FINANCE.maxLoanAmount.get()) {
            return TakeLoanResult.EXCEEDS_MAX_AMOUNT;
        }

        EconomyManager.deposit(server, cityId, amount);

        Loan loan = new Loan(cityId, amount, amount, System.currentTimeMillis());
        data(server).loans().put(cityId, loan);
        data(server).setDirty();

        NeoForge.EVENT_BUS.post(new LoanTakenEvent(cityId, amount));
        return TakeLoanResult.SUCCESS;
    }

    /**
     * Zahlt auf den laufenden Kredit einer Stadt zurück. Zahlt der Spieler mehr an, als noch
     * offen ist, wird der Betrag still auf die Restschuld gekappt (kein Fehler). Bucht die
     * tatsächliche Rückzahlung über {@link EconomyManager#withdraw}; reicht die Stadtkasse nicht,
     * bleibt der Kredit unverändert.
     */
    public static RepayResult repay(MinecraftServer server, CityId cityId, long amount) {
        Optional<Loan> maybeLoan = activeLoanOf(server, cityId);
        if (maybeLoan.isEmpty()) {
            return RepayResult.NO_ACTIVE_LOAN;
        }
        Loan loan = maybeLoan.get();

        long actualAmount = Math.min(amount, loan.outstandingBalance());
        if (actualAmount <= 0) {
            return RepayResult.SUCCESS;
        }

        if (EconomyManager.withdraw(server, cityId, actualAmount) != EconomyManager.TransactionResult.SUCCESS) {
            return RepayResult.INSUFFICIENT_FUNDS;
        }

        long remaining = loan.outstandingBalance() - actualAmount;
        if (remaining <= 0) {
            data(server).loans().remove(cityId);
        } else {
            loan.setOutstandingBalance(remaining);
        }
        data(server).setDirty();

        NeoForge.EVENT_BUS.post(new LoanRepaidEvent(cityId, actualAmount, Math.max(remaining, 0)));
        return RepayResult.SUCCESS;
    }

    /**
     * Lässt in konfigurierbarem Intervall Zinseszins auf alle laufenden Kredite auflaufen. Rein
     * buchhalterisch, ohne Kassenbewegung.
     */
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        int intervalTicks = CommonConfig.FINANCE.interestIntervalTicks.get();
        if (server.getTickCount() % intervalTicks != 0) {
            return;
        }

        double rate = CommonConfig.FINANCE.interestRate.get();
        boolean changed = false;
        for (Loan loan : data(server).loans().values()) {
            long interest = Math.round(loan.outstandingBalance() * rate);
            if (interest > 0) {
                loan.setOutstandingBalance(loan.outstandingBalance() + interest);
                changed = true;
            }
        }
        if (changed) {
            data(server).setDirty();
        }
    }

    private static LoanSavedData data(MinecraftServer server) {
        ServerLevel level = SavedDataAccess.globalLevel(server);
        return SavedDataAccess.get(level, FACTORY, DATA_ID);
    }
}
