package com.urbanexpansion.city;

import com.minecolonies.api.IMinecoloniesAPI;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.eventbus.events.colony.ColonyCreatedModEvent;
import com.minecolonies.api.eventbus.events.colony.ColonyDeletedModEvent;
import com.minecolonies.api.eventbus.events.colony.ColonyNameChangedModEvent;
import com.urbanexpansion.events.CityFoundedEvent;
import com.urbanexpansion.land.LandManager;
import com.urbanexpansion.land.MineColoniesClaimSync;
import com.urbanexpansion.land.PlotManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.common.NeoForge;

import java.util.HashSet;
import java.util.Set;

/**
 * Bindet Urban Expansion an den Lebenszyklus von MineColonies-Kolonien an.
 *
 * <p>MineColonies postet Kolonie-Events über sein eigenes {@code EventBus}-System (nicht über
 * {@link net.neoforged.neoforge.common.NeoForge#EVENT_BUS}). Dort wird eine neue {@link City}
 * gegründet, sobald eine Kolonie entsteht, und wieder entfernt, sobald sie gelöscht wird.</p>
 */
public final class ColonyLifecycleListener {

    private ColonyLifecycleListener() {
    }

    public static void register() {
        IMinecoloniesAPI.getInstance().getEventBus().subscribe(ColonyCreatedModEvent.class, ColonyLifecycleListener::onColonyCreated);
        IMinecoloniesAPI.getInstance().getEventBus().subscribe(ColonyDeletedModEvent.class, ColonyLifecycleListener::onColonyDeleted);
        IMinecoloniesAPI.getInstance().getEventBus().subscribe(ColonyNameChangedModEvent.class, ColonyLifecycleListener::onColonyNameChanged);
    }

    private static void onColonyCreated(ColonyCreatedModEvent event) {
        IColony colony = event.getColony();
        MinecraftServer server = server(colony);
        CityId id = new CityId(colony.getDimension(), colony.getID());

        City city = CityManager.found(server, id, colony.getPermissions().getOwner(), colony.getName(), colony.getCenter());
        reconcileStartArea(server, (ServerLevel) colony.getWorld(), colony, city);

        NeoForge.EVENT_BUS.post(new CityFoundedEvent(city));

        ServerPlayer owner = server.getPlayerList().getPlayer(city.owner());
        if (owner != null) {
            owner.sendSystemMessage(Component.translatable("urbanexpansion.city.founded", city.name(), city.treasuryBalance()));
        }
    }

    /**
     * Ersetzt den automatischen MineColonies-Radius durch unser eigenes Gründungsgebiet:
     * beansprucht {@code city.startAreaChunks()} (aufgeteilt in Plots, siehe
     * {@link PlotManager#grantStartingArea}) als kostenlose Grundstücke, und gibt alles frei, was
     * MineColonies bei der Gründung selbst automatisch mitbeansprucht hat, aber außerhalb davon
     * liegt (siehe {@link MineColoniesClaimSync#chunksClaimedBy}).
     */
    private static void reconcileStartArea(MinecraftServer server, ServerLevel level, IColony colony, City city) {
        Set<ChunkPos> startArea = city.startAreaChunks();

        PlotManager.grantStartingArea(server, level, city);

        Set<ChunkPos> autoClaimed = new HashSet<>(MineColoniesClaimSync.chunksClaimedBy(level, colony.getID()));
        autoClaimed.removeAll(startArea);
        for (ChunkPos pos : autoClaimed) {
            MineColoniesClaimSync.unclaim(level, pos);
        }
    }

    private static void onColonyDeleted(ColonyDeletedModEvent event) {
        IColony colony = event.getColony();
        CityId id = new CityId(colony.getDimension(), colony.getID());
        MinecraftServer server = server(colony);
        LandManager.releaseAll(server, id);
        PlotManager.releaseAll(server, id);
        CityManager.remove(server, id);
    }

    private static void onColonyNameChanged(ColonyNameChangedModEvent event) {
        IColony colony = event.getColony();
        CityId id = new CityId(colony.getDimension(), colony.getID());
        CityManager.updateName(server(colony), id, colony.getName());
    }

    private static MinecraftServer server(IColony colony) {
        return ((ServerLevel) colony.getWorld()).getServer();
    }
}
