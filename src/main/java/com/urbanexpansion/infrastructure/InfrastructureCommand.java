package com.urbanexpansion.infrastructure;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.urbanexpansion.city.City;
import com.urbanexpansion.city.CityId;
import com.urbanexpansion.city.CityManager;
import com.urbanexpansion.land.ChunkKey;
import com.urbanexpansion.land.LandManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Optional;

/**
 * {@code /urbanexpansion city infrastructure info} — zeigt Straße/Wasser/Strom sowie die daraus
 * berechnete Effizienz für den Chunk, in dem der Spieler steht. Bleibt bewusst dünn wie
 * {@code LandCommand}: die eigentliche Logik steckt in {@link InfrastructureManager}/
 * {@link EfficiencyCalculator}.
 */
public final class InfrastructureCommand {

    private InfrastructureCommand() {
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("urbanexpansion")
                .then(Commands.literal("city")
                        .then(Commands.literal("infrastructure")
                                .then(Commands.literal("info").executes(InfrastructureCommand::info)))));
    }

    private static int info(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = source.getLevel();

        ChunkKey chunk = new ChunkKey(level.dimension(), new ChunkPos(player.blockPosition()));
        Optional<CityId> ownerId = LandManager.ownerOf(source.getServer(), chunk);
        if (ownerId.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("urbanexpansion.infrastructure.info.unclaimed"), false);
            return 1;
        }

        Optional<City> city = CityManager.byId(source.getServer(), ownerId.get());
        if (city.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("urbanexpansion.infrastructure.info.unclaimed"), false);
            return 1;
        }

        InfrastructureManager.SupplyStatus status = InfrastructureManager.statusOf(source.getServer(), city.get(), chunk);
        int efficiency = EfficiencyCalculator.efficiencyOf(source.getServer(), city.get(), chunk);
        source.sendSuccess(() -> Component.translatable(
                "urbanexpansion.infrastructure.info.status",
                yesNo(status.road()), yesNo(status.water()), yesNo(status.power()), efficiency
        ), false);
        return 1;
    }

    private static Component yesNo(boolean value) {
        return Component.translatable(value ? "urbanexpansion.generic.yes" : "urbanexpansion.generic.no");
    }
}
