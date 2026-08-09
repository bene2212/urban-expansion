package com.urbanexpansion.ui;

import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.urbanexpansion.city.CityId;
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
        IColony colony = IColonyManager.getInstance().getIColonyByOwner(player.serverLevel(), player);
        if (colony == null) {
            return;
        }

        CityId cityId = new CityId(colony.getDimension(), colony.getID());
        action.run(player.getServer(), cityId);

        DashboardCommand.buildSnapshotFor(player.getServer(), colony)
                .ifPresent(snapshot -> PacketDistributor.sendToPlayer(player, snapshot));
    }

    @FunctionalInterface
    private interface LoanAction {
        void run(MinecraftServer server, CityId cityId);
    }
}
