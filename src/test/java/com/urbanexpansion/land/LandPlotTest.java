package com.urbanexpansion.land;

import com.urbanexpansion.city.CityId;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LandPlotTest {

    @Test
    void chunkKeyRoundTripsThroughNbt() {
        ChunkKey original = new ChunkKey(Level.OVERWORLD, new ChunkPos(3, -7));

        ChunkKey loaded = ChunkKey.load(original.save(new CompoundTag()));

        assertEquals(original, loaded);
    }

    @Test
    void landPlotRoundTripsThroughNbt() {
        CityId owner = new CityId(Level.OVERWORLD, 1);
        LandPlot original = new LandPlot(new ChunkKey(Level.OVERWORLD, new ChunkPos(3, -7)), owner, 12345L);

        LandPlot loaded = LandPlot.load(original.save(new CompoundTag()), null);

        assertEquals(original.chunk(), loaded.chunk());
        assertEquals(original.owner(), loaded.owner());
        assertEquals(original.claimedAt(), loaded.claimedAt());
    }
}
