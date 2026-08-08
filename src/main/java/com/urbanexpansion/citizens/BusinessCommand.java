package com.urbanexpansion.citizens;

import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.urbanexpansion.city.CityId;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * {@code /urbanexpansion city businesses info} — zeigt Anzahl Unternehmen, Summe Einnahmen und
 * Summe Gewinn der eigenen Stadt. Keine Einzel-Unternehmen-Abfrage (keine Gebäude-Auswahl/UI
 * vorhanden) — Aggregat-Abfrage passend zu {@code city citizens info} (Phase 9). Bleibt bewusst
 * dünn wie {@code LandCommand}: die eigentliche Logik steckt in {@link BusinessManager}.
 */
public final class BusinessCommand {

    private BusinessCommand() {
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("urbanexpansion")
                .then(Commands.literal("city")
                        .then(Commands.literal("businesses")
                                .then(Commands.literal("info").executes(BusinessCommand::info)))));
    }

    private static int info(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = source.getLevel();

        IColony colony = IColonyManager.getInstance().getIColonyByOwner(level, player);
        if (colony == null) {
            source.sendFailure(Component.translatable("urbanexpansion.land.noColony"));
            return 0;
        }

        CityId cityId = new CityId(colony.getDimension(), colony.getID());

        int businessCount = 0;
        long totalRevenue = 0;
        long totalProfit = 0;
        for (Business business : BusinessManager.businessesOf(source.getServer(), cityId)) {
            businessCount++;
            totalRevenue += business.totalRevenue();
            totalProfit += business.balance();
        }

        int finalBusinessCount = businessCount;
        long finalTotalRevenue = totalRevenue;
        long finalTotalProfit = totalProfit;
        source.sendSuccess(() -> Component.translatable(
                "urbanexpansion.citizens.businesses.info", finalBusinessCount, finalTotalRevenue, finalTotalProfit
        ), false);
        return 1;
    }
}
