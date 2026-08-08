package com.urbanexpansion.citizens;

import com.minecolonies.api.colony.ICitizenData;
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

import java.util.Optional;

/**
 * {@code /urbanexpansion city citizens info} — zeigt Bürgeranzahl, Anzahl beschäftigt und
 * Gesamtvermögen aller Bürger der eigenen Stadt. Keine Einzel-Bürger-Abfrage (keine
 * Entity-Auswahl/UI vorhanden) — Aggregat-Abfrage passend zu den bestehenden
 * {@code city treasury}/{@code city loan}/{@code city infrastructure}-Befehlen. Bleibt bewusst
 * dünn wie {@code LandCommand}: die eigentliche Logik steckt in {@link CitizenEconomyManager}.
 */
public final class CitizenCommand {

    private CitizenCommand() {
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("urbanexpansion")
                .then(Commands.literal("city")
                        .then(Commands.literal("citizens")
                                .then(Commands.literal("info").executes(CitizenCommand::info)))));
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

        int citizenCount = colony.getCitizenManager().getCurrentCitizenCount();
        long employedCount = colony.getCitizenManager().getCitizens().stream()
                .filter(citizen -> citizen.getJob() != null)
                .count();

        long totalWealth = 0;
        for (Citizen citizen : CitizenEconomyManager.walletsOf(source.getServer(), cityId)) {
            totalWealth += citizen.balance();
        }
        long finalTotalWealth = totalWealth;

        source.sendSuccess(() -> Component.translatable(
                "urbanexpansion.citizens.info", citizenCount, employedCount, finalTotalWealth
        ), false);
        return 1;
    }
}
