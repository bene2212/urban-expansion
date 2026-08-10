package com.urbanexpansion.network;

import com.urbanexpansion.ui.ClientDashboardResponseHandler;
import com.urbanexpansion.ui.ClientPlotsResponseHandler;
import com.urbanexpansion.ui.ServerDashboardRequestHandler;
import com.urbanexpansion.ui.ServerLandPurchaseHandler;
import com.urbanexpansion.ui.ServerLoanActionHandler;
import com.urbanexpansion.ui.ServerPlotSaleHandler;
import com.urbanexpansion.ui.ServerPlotsRequestHandler;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadHandler;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Registriert alle Client-Server-Pakete von Urban Expansion. {@link #register} läuft über den
 * gemeinsamen Mod-Event-Bus auf beiden Seiten (Client UND dedizierter Server).
 *
 * <p>Der Handler für {@link DashboardPayload}/{@link PlotsPayload} wird nur auf dem Client per
 * Methodenreferenz auf {@link ClientDashboardResponseHandler}/{@link ClientPlotsResponseHandler}
 * gesetzt: eine Methodenreferenz löst beim ersten Erreichen dieser Codezeile das Laden der
 * Zielklasse aus (invokedynamic-Bootstrap) — auf einem dedizierten Server würde das die
 * client-only {@link com.urbanexpansion.ui.WindowDashboardPage}/{@link com.urbanexpansion.ui.WindowPlotsPage}
 * (letztlich BlockUI-/{@code Screen}-Klassen) laden und mit einem {@code BootstrapMethodError}
 * abstürzen, obwohl der Handler dort nie aufgerufen würde (der Server empfängt sein eigenes
 * clientbound Paket nie). Der {@link FMLEnvironment#dist}-Zweig sorgt dafür, dass diese
 * Methodenreferenz auf dem Server nie ausgewertet wird; der Server registriert stattdessen einen
 * No-Op-Handler, damit Typ und {@link net.minecraft.network.codec.StreamCodec} trotzdem für den
 * Versand über {@link net.neoforged.neoforge.network.PacketDistributor} bekannt sind.</p>
 */
public final class NetworkHandler {

    private NetworkHandler() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        IPayloadHandler<DashboardPayload> dashboardHandler = FMLEnvironment.dist.isClient()
                ? ClientDashboardResponseHandler::handle
                : (payload, context) -> { };
        registrar.playToClient(DashboardPayload.TYPE, DashboardPayload.STREAM_CODEC, dashboardHandler);

        IPayloadHandler<PlotsPayload> plotsHandler = FMLEnvironment.dist.isClient()
                ? ClientPlotsResponseHandler::handle
                : (payload, context) -> { };
        registrar.playToClient(PlotsPayload.TYPE, PlotsPayload.STREAM_CODEC, plotsHandler);

        // ServerDashboardRequestHandler/ServerLandPurchaseHandler/ServerLoanActionHandler/
        // ServerPlotsRequestHandler/ServerPlotSaleHandler reference no client-only classes, so it is
        // safe to classload on both dists — unlike the clientbound handlers above, no dist guard needed.
        registrar.playToServer(RequestDashboardPayload.TYPE, RequestDashboardPayload.STREAM_CODEC,
                ServerDashboardRequestHandler::handle);
        registrar.playToServer(RequestLandPurchasePayload.TYPE, RequestLandPurchasePayload.STREAM_CODEC,
                ServerLandPurchaseHandler::handle);
        registrar.playToServer(RequestTakeLoanPayload.TYPE, RequestTakeLoanPayload.STREAM_CODEC,
                ServerLoanActionHandler::handleTake);
        registrar.playToServer(RequestRepayLoanPayload.TYPE, RequestRepayLoanPayload.STREAM_CODEC,
                ServerLoanActionHandler::handleRepay);
        registrar.playToServer(RequestPlotsPayload.TYPE, RequestPlotsPayload.STREAM_CODEC,
                ServerPlotsRequestHandler::handle);
        registrar.playToServer(RequestPlotSalePayload.TYPE, RequestPlotSalePayload.STREAM_CODEC,
                ServerPlotSaleHandler::handle);
    }
}
