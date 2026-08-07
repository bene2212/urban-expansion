package com.urbanexpansion.finance;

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

import java.util.Optional;

/**
 * {@code /urbanexpansion city loan take|repay|info} — Kreditverwaltung für die eigene Stadt.
 * Anders als {@code /city treasury} (Phase 4) kein Operator-Werkzeug: Kreditaufnahme/-rückzahlung
 * ist eine normale strategische Entscheidung der Stadtführung. Bleibt bewusst dünn wie
 * {@code LandCommand}: die eigentliche Logik steckt in {@link LoanManager}.
 */
public final class LoanCommand {

    private LoanCommand() {
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("urbanexpansion")
                .then(Commands.literal("city")
                        .then(Commands.literal("loan")
                                .then(Commands.literal("take")
                                        .then(Commands.argument("amount", LongArgumentType.longArg(1))
                                                .executes(LoanCommand::take)))
                                .then(Commands.literal("repay")
                                        .then(Commands.argument("amount", LongArgumentType.longArg(1))
                                                .executes(LoanCommand::repay)))
                                .then(Commands.literal("info").executes(LoanCommand::info)))));
    }

    private static int take(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        long amount = LongArgumentType.getLong(context, "amount");

        Optional<CityId> cityId = ownColonyOf(context);
        if (cityId.isEmpty()) {
            source.sendFailure(Component.translatable("urbanexpansion.land.noColony"));
            return 0;
        }

        LoanManager.TakeLoanResult result = LoanManager.takeLoan(source.getServer(), cityId.get(), amount);
        if (result == LoanManager.TakeLoanResult.SUCCESS) {
            source.sendSuccess(() -> Component.translatable("urbanexpansion.finance.loan.taken", amount), true);
            return 1;
        }

        String key = result == LoanManager.TakeLoanResult.ALREADY_HAS_LOAN
                ? "urbanexpansion.finance.loan.alreadyHasLoan"
                : "urbanexpansion.finance.loan.exceedsMaxAmount";
        source.sendFailure(Component.translatable(key));
        return 0;
    }

    private static int repay(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        long amount = LongArgumentType.getLong(context, "amount");

        Optional<CityId> cityId = ownColonyOf(context);
        if (cityId.isEmpty()) {
            source.sendFailure(Component.translatable("urbanexpansion.land.noColony"));
            return 0;
        }

        LoanManager.RepayResult result = LoanManager.repay(source.getServer(), cityId.get(), amount);
        if (result == LoanManager.RepayResult.SUCCESS) {
            source.sendSuccess(() -> Component.translatable("urbanexpansion.finance.loan.repaid", amount), true);
            return 1;
        }

        String key = result == LoanManager.RepayResult.NO_ACTIVE_LOAN
                ? "urbanexpansion.finance.loan.noActiveLoan"
                : "urbanexpansion.finance.loan.insufficientFunds";
        source.sendFailure(Component.translatable(key));
        return 0;
    }

    private static int info(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();

        Optional<CityId> cityId = ownColonyOf(context);
        if (cityId.isEmpty()) {
            source.sendFailure(Component.translatable("urbanexpansion.land.noColony"));
            return 0;
        }

        Optional<Loan> loan = LoanManager.activeLoanOf(source.getServer(), cityId.get());
        if (loan.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("urbanexpansion.finance.loan.info.none"), false);
            return 1;
        }

        long outstanding = loan.get().outstandingBalance();
        source.sendSuccess(() -> Component.translatable("urbanexpansion.finance.loan.info.active", outstanding), false);
        return 1;
    }

    private static Optional<CityId> ownColonyOf(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = source.getLevel();

        IColony colony = IColonyManager.getInstance().getIColonyByOwner(level, player);
        return colony == null ? Optional.empty() : Optional.of(new CityId(colony.getDimension(), colony.getID()));
    }
}
