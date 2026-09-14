package com.urbanexpansion;

import com.mojang.logging.LogUtils;
import com.urbanexpansion.citizens.BusinessCycleManager;
import com.urbanexpansion.citizens.CitizenLifecycleListener;
import com.urbanexpansion.citizens.HappinessManager;
import com.urbanexpansion.citizens.WageManager;
import com.urbanexpansion.city.ColonyLifecycleListener;
import com.urbanexpansion.config.CommonConfig;
import com.urbanexpansion.economy.EconomyCommand;
import com.urbanexpansion.economy.TaxManager;
import com.urbanexpansion.events.ModReadyEvent;
import com.urbanexpansion.finance.LoanCommand;
import com.urbanexpansion.finance.LoanManager;
import com.urbanexpansion.infrastructure.InfrastructureCommand;
import com.urbanexpansion.land.LandCommand;
import com.urbanexpansion.land.LandValueRefreshManager;
import com.urbanexpansion.network.NetworkHandler;
import com.urbanexpansion.ui.DashboardCommand;
import com.urbanexpansion.ui.PlotsCommand;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

/**
 * Einstiegspunkt von Urban Expansion.
 *
 * <p>Diese Klasse initialisiert ausschliesslich modubergreifende Infrastruktur
 * (Konfiguration, Registrierung am Event-Bus). Fachliche Logik gehoert in die
 * jeweiligen Fachmodule ({@code city}, {@code economy}, {@code finance}, {@code land},
 * {@code infrastructure}, {@code citizens}, {@code ui}, {@code network}).</p>
 */
@Mod(UrbanExpansionMod.MODID)
public class UrbanExpansionMod {

    public static final String MODID = "urbanexpansion";
    public static final Logger LOGGER = LogUtils.getLogger();

    public UrbanExpansionMod(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.COMMON, CommonConfig.SPEC);

        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(NetworkHandler::register);
        NeoForge.EVENT_BUS.addListener(LandCommand::register);
        NeoForge.EVENT_BUS.addListener(LandValueRefreshManager::onServerTick);
        NeoForge.EVENT_BUS.addListener(EconomyCommand::register);
        NeoForge.EVENT_BUS.addListener(TaxManager::onServerTick);
        NeoForge.EVENT_BUS.addListener(LoanCommand::register);
        NeoForge.EVENT_BUS.addListener(LoanManager::onServerTick);
        NeoForge.EVENT_BUS.addListener(InfrastructureCommand::register);
        NeoForge.EVENT_BUS.addListener(WageManager::onServerTick);
        NeoForge.EVENT_BUS.addListener(BusinessCycleManager::onServerTick);
        NeoForge.EVENT_BUS.addListener(HappinessManager::onServerTick);
        NeoForge.EVENT_BUS.addListener(DashboardCommand::register);
        NeoForge.EVENT_BUS.addListener(PlotsCommand::register);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        LOGGER.info("Urban Expansion startet ({})", MODID);
        ColonyLifecycleListener.register();
        CitizenLifecycleListener.register();
        NeoForge.EVENT_BUS.post(new ModReadyEvent());
    }
}
