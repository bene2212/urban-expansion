package com.urbanexpansion.ui;

import com.urbanexpansion.city.CityId;
import com.urbanexpansion.city.MineColoniesCityContextResolver;
import com.urbanexpansion.finance.LoanManager;
import com.urbanexpansion.network.DashboardPayload;
import com.urbanexpansion.network.RequestRepayLoanPayload;
import com.urbanexpansion.network.RequestTakeLoanPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Serverseitiger Handler für die "Kredit aufnehmen"/"Kredit zurückzahlen"-Buttons im Budget-Bereich
 * des {@link WindowDashboardPage}. Ruft {@link LoanManager#takeLoan}/{@link LoanManager#repay} —
 * denselben Weg wie {@code LoanCommand} — und sendet danach immer einen frischen
 * {@link DashboardPayload} zurück, damit sich Budget/Kreditstand sofort aktualisieren.
 */
public final class ServerLoanActionHandler {

    private ServerLoanActionHandler() {
    }

    public static void handleTake(RequestTakeLoanPayload payload, IPayloadContext context) {
        withCity((server, cityId) -> LoanManager.takeLoan(server, cityId, payload.amount()), context);
    }

    public static void handleRepay(RequestRepayLoanPayload payload, IPayloadContext context) {
        withCity((server, cityId) -> LoanManager.repay(server, cityId, payload.amount()), context);
    }

    private static void withCity(LoanAction action, IPayloadContext context) {
        ServerPlayer player = (ServerPlayer) context.player();
        MineColoniesCityContextResolver.INSTANCE.ownedCityOf(player).ifPresent(cityContext -> {
            action.run(player.getServer(), cityContext.cityId());
            PacketDistributor.sendToPlayer(player, DashboardCommand.buildSnapshotFor(player.getServer(), cityContext));
        });
    }

    @FunctionalInterface
    private interface LoanAction {
        void run(MinecraftServer server, CityId cityId);
    }
}
