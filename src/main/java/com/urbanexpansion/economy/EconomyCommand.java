package com.urbanexpansion.economy;

import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.mojang.brigadier.arguments.LongArgumentType;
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
 * {@code /urbanexpansion city treasury deposit|withdraw <amount>} — Operator-Werkzeug, um die
 * Stadtkasse der eigenen Kolonie zu korrigieren oder (solange es vor Phase 5 noch keine Steuern
 * gibt) überhaupt Einnahmen zu erzeugen. Bleibt bewusst dünn wie {@code LandCommand}: die
 * eigentliche Logik steckt in {@link EconomyManager}.
 */
public final class EconomyCommand {

    private EconomyCommand() {
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("urbanexpansion")
                .then(Commands.literal("city")
                        .then(Commands.literal("treasury")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.literal("deposit")
                                        .then(Commands.argument("amount", LongArgumentType.longArg(1))
                                                .executes(context -> transact(context, true))))
                                .then(Commands.literal("withdraw")
                                        .then(Commands.argument("amount", LongArgumentType.longArg(1))
                                                .executes(context -> transact(context, false)))))));
    }

    private static int transact(CommandContext<CommandSourceStack> context, boolean deposit) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = source.getLevel();
        long amount = LongArgumentType.getLong(context, "amount");

        IColony colony = IColonyManager.getInstance().getIColonyByOwner(level, player);
        if (colony == null) {
            source.sendFailure(Component.translatable("urbanexpansion.land.noColony"));
            return 0;
        }

        CityId cityId = new CityId(colony.getDimension(), colony.getID());
        EconomyManager.TransactionResult result = deposit
                ? EconomyManager.deposit(source.getServer(), cityId, amount)
                : EconomyManager.withdraw(source.getServer(), cityId, amount);

        if (result == EconomyManager.TransactionResult.SUCCESS) {
            String key = deposit ? "urbanexpansion.economy.treasury.deposited" : "urbanexpansion.economy.treasury.withdrawn";
            source.sendSuccess(() -> Component.translatable(key, amount), true);
            return 1;
        }

        String key = result == EconomyManager.TransactionResult.INSUFFICIENT_FUNDS
                ? "urbanexpansion.economy.treasury.insufficientFunds"
                : "urbanexpansion.economy.treasury.cityNotFound";
        source.sendFailure(Component.translatable(key));
        return 0;
    }
}
