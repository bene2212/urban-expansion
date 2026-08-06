package com.urbanexpansion.land;

import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.urbanexpansion.city.City;
import com.urbanexpansion.city.CityId;
import com.urbanexpansion.city.CityManager;
import com.urbanexpansion.events.LandClaimedEvent;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Optional;

/**
 * {@code /urbanexpansion land buy|info} — Interaktion mit dem Grundstückssystem, solange es noch
 * keine Rathaus-UI gibt (Phase 11). Bleibt bewusst dünn: die eigentliche Logik steckt in
 * {@link LandManager}, hier wird nur zwischen Spieler/Chat und {@link LandManager} vermittelt.
 */
public final class LandCommand {

    private LandCommand() {
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("urbanexpansion")
                .then(Commands.literal("land")
                        .then(Commands.literal("buy").executes(LandCommand::buy))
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
        ChunkKey chunk = new ChunkKey(colony.getDimension(), new ChunkPos(player.blockPosition()));

        Optional<City> city = CityManager.byId(source.getServer(), cityId);
        long price = city.map(c -> LandManager.priceOf(source.getServer(), chunk, c.center())).orElse(0L);

        LandManager.PurchaseResult result = LandManager.purchase(source.getServer(), cityId, chunk);

        if (result == LandManager.PurchaseResult.SUCCESS) {
            MineColoniesClaimSync.claim(level, chunk.pos(), colony.getID());
            LandPlot plot = new LandPlot(chunk, cityId, System.currentTimeMillis());
            NeoForge.EVENT_BUS.post(new LandClaimedEvent(plot));
            source.sendSuccess(() -> Component.translatable("urbanexpansion.land.buy.success", price), true);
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

        long price = LandManager.priceOf(source.getServer(), chunk, ownColony.get().center());
        source.sendSuccess(() -> Component.translatable("urbanexpansion.land.info.unclaimedWithPrice", price), false);
        return 1;
    }

    private static String messageKeyFor(LandManager.PurchaseResult result) {
        return switch (result) {
            case ALREADY_OWNED -> "urbanexpansion.land.buy.alreadyOwned";
            case NOT_ADJACENT -> "urbanexpansion.land.buy.notAdjacent";
            case LIMIT_REACHED -> "urbanexpansion.land.buy.limitReached";
            case INSUFFICIENT_FUNDS -> "urbanexpansion.land.buy.insufficientFunds";
            case CITY_NOT_FOUND -> "urbanexpansion.land.buy.cityNotFound";
            case SUCCESS -> throw new IllegalArgumentException("SUCCESS has no failure message");
        };
    }
}
