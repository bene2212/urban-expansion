package com.urbanexpansion.network;

import com.urbanexpansion.UrbanExpansionMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Snapshot einer Stadt für das Rathaus-Dashboard ({@link com.urbanexpansion.ui.WindowDashboardPage}).
 * Wird serverseitig aus allen bisherigen Modulen zusammengestellt (siehe
 * {@code com.urbanexpansion.ui.DashboardCommand}) und an den anfragenden Spieler gesendet —
 * entweder einmalig (Rathaus öffnen) oder als Refresh nach einer Aktion (Kredit), damit die
 * Anzeige nach jeder Änderung aktuell bleibt. Die Grundstückskarte lebt seit der Einführung eines
 * eigenen "Grundstücke"-Reiters nicht mehr hier, sondern in {@link PlotsPayload}.
 */
public record DashboardPayload(String cityName, BudgetInfo budget, StatsInfo stats)
        implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<DashboardPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(UrbanExpansionMod.MODID, "dashboard"));

    public static final StreamCodec<ByteBuf, DashboardPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, DashboardPayload::cityName,
            BudgetInfo.STREAM_CODEC, DashboardPayload::budget,
            StatsInfo.STREAM_CODEC, DashboardPayload::stats,
            DashboardPayload::new
    );

    @Override
    public CustomPacketPayload.Type<DashboardPayload> type() {
        return TYPE;
    }
}
