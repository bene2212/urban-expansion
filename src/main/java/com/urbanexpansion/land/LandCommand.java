package com.urbanexpansion.land;

import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.urbanexpansion.city.City;
import com.urbanexpansion.city.CityId;
import com.urbanexpansion.city.CityManager;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Optional;

/**
 * {@code /urbanexpansion land buy|sell|info} — Chat-Befehl-Zugriff auf das Grundstückssystem,
 * gedacht für Fernzugriff/Automatisierung. Der normale Weg für Spieler ist die interaktive
 * Grundstückskarte im "Grundstücke"-Reiter des Rathauses ({@code WindowPlotsPage}/{@code
 * ServerLandPurchaseHandler}/{@code ServerPlotSaleHandler}) — alle Wege nutzen dieselben
 * {@link PlotManager#purchase}/{@link PlotManager#sell}. Bleibt bewusst dünn: die eigentliche Logik
 * steckt in {@link PlotManager}, hier wird nur zwischen Spieler/Chat und {@link PlotManager}
 * vermittelt. Kauft/verkauft/zeigt seit der Umstellung auf das Gründungsgebiet-+-Plot-System den
 * Plot, der den aktuellen Spieler-Chunk enthält — nicht mehr den einzelnen Chunk.
 */
public final class LandCommand {

    private LandCommand() {
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("urbanexpansion")
                .then(Commands.literal("land")
                        .then(Commands.literal("buy").executes(LandCommand::buy))
                        .then(Commands.literal("sell").executes(LandCommand::sell))
                        .then(Commands.literal("info").executes(LandCommand::info))));
    }

    private static int buy(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = source.getLevel();

        IColony colony = IColonyManager.getInstance().getIColonyByOwner(level, player);
        if (colony == null) {
            source.sendFailure(Component.translatable("urbanexpansion.land.noColony"));
            return 0;
        }

        CityId cityId = new CityId(colony.getDimension(), colony.getID());
        Optional<City> city = CityManager.byId(source.getServer(), cityId);
        if (city.isEmpty()) {
            source.sendFailure(Component.translatable("urbanexpansion.land.buy.cityNotFound"));
            return 0;
        }

        PlotId plotId = plotContainingPlayer(cityId, player, city.get());
        long price = PlotManager.priceOf(source.getServer(), plotId, city.get().center(), city.get().plotSizeChunks());

        PlotManager.PurchaseResult result = PlotManager.purchase(source.getServer(), cityId, plotId);

        if (result == PlotManager.PurchaseResult.SUCCESS) {
            source.sendSuccess(() -> Component.translatable("urbanexpansion.land.buy.success", price), true);
            return 1;
        }

        source.sendFailure(Component.translatable(messageKeyFor(result)));
        return 0;
    }

    private static int sell(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = source.getLevel();

        IColony colony = IColonyManager.getInstance().getIColonyByOwner(level, player);
        if (colony == null) {
            source.sendFailure(Component.translatable("urbanexpansion.land.noColony"));
            return 0;
        }

        CityId cityId = new CityId(colony.getDimension(), colony.getID());
        Optional<City> city = CityManager.byId(source.getServer(), cityId);
        if (city.isEmpty()) {
            source.sendFailure(Component.translatable("urbanexpansion.land.sell.cityNotFound"));
            return 0;
        }

        PlotId plotId = plotContainingPlayer(cityId, player, city.get());
        long refund = PlotManager.refundOf(source.getServer(), plotId);

        PlotManager.SaleResult result = PlotManager.sell(source.getServer(), cityId, plotId);

        if (result == PlotManager.SaleResult.SUCCESS) {
            source.sendSuccess(() -> Component.translatable("urbanexpansion.land.sell.success", refund), true);
            return 1;
        }

        source.sendFailure(Component.translatable(messageKeyFor(result)));
        return 0;
    }

    private static int info(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = source.getLevel();

        ChunkKey chunk = new ChunkKey(level.dimension(), new ChunkPos(player.blockPosition()));
        Optional<CityId> owner = LandManager.ownerOf(source.getServer(), chunk);

        if (owner.isPresent()) {
            Optional<City> city = CityManager.byId(source.getServer(), owner.get());
            String cityName = city.map(City::name).orElse("?");
            source.sendSuccess(() -> Component.translatable("urbanexpansion.land.info.owned", cityName), false);
            return 1;
        }

        // Für unbeanspruchte Chunks lässt sich der Preis nur relativ zur eigenen Stadt anzeigen.
        IColony colony = IColonyManager.getInstance().getIColonyByOwner(level, player);
        Optional<City> ownColony = colony == null
                ? Optional.empty()
                : CityManager.byId(source.getServer(), new CityId(colony.getDimension(), colony.getID()));

        if (ownColony.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("urbanexpansion.land.info.unclaimed"), false);
            return 1;
        }

        City city = ownColony.get();
        PlotId plotId = plotContainingPlayer(city.id(), player, city);
        long price = PlotManager.priceOf(source.getServer(), plotId, city.center(), city.plotSizeChunks());
        source.sendSuccess(() -> Component.translatable("urbanexpansion.land.info.unclaimedWithPrice", price), false);
        return 1;
    }

    private static PlotId plotContainingPlayer(CityId cityId, ServerPlayer player, City city) {
        ChunkPos townHallChunk = new ChunkPos(city.center());
        ChunkPos playerChunk = new ChunkPos(player.blockPosition());
        return PlotManager.plotContaining(cityId, playerChunk, townHallChunk, city.plotSizeChunks());
    }

    private static String messageKeyFor(PlotManager.PurchaseResult result) {
        return switch (result) {
            case ALREADY_OWNED -> "urbanexpansion.land.buy.alreadyOwned";
            case NOT_ADJACENT -> "urbanexpansion.land.buy.notAdjacent";
            case LIMIT_REACHED -> "urbanexpansion.land.buy.limitReached";
            case INSUFFICIENT_FUNDS -> "urbanexpansion.land.buy.insufficientFunds";
            case CLAIM_FAILED -> "urbanexpansion.land.buy.claimFailed";
            case CITY_NOT_FOUND -> "urbanexpansion.land.buy.cityNotFound";
            case SUCCESS -> throw new IllegalArgumentException("SUCCESS has no failure message");
        };
    }

    private static String messageKeyFor(PlotManager.SaleResult result) {
        return switch (result) {
            case NOT_OWNED -> "urbanexpansion.land.sell.notOwned";
            case CANNOT_SELL_STARTING_PLOT -> "urbanexpansion.land.sell.cannotSellStartingPlot";
            case WOULD_DISCONNECT_CITY -> "urbanexpansion.land.sell.wouldDisconnectCity";
            case PROTECTED_BUILDING -> "urbanexpansion.land.sell.protectedBuilding";
            case PROTECTED_WORK_ORDER -> "urbanexpansion.land.sell.protectedWorkOrder";
            case RELEASE_FAILED -> "urbanexpansion.land.sell.releaseFailed";
            case CITY_NOT_FOUND -> "urbanexpansion.land.sell.cityNotFound";
            case SUCCESS -> throw new IllegalArgumentException("SUCCESS has no failure message");
        };
    }
}
