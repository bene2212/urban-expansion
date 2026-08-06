package com.urbanexpansion.save;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.saveddata.SavedData;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft anhand einer minimalen Beispiel-Implementierung, dass das im {@code save}-Modul
 * dokumentierte {@link SavedData}-Muster (siehe {@link SavedDataAccess}) funktioniert.
 */
class ExampleSavedDataTest {

    private static final class ExampleData extends SavedData {
        boolean flag;

        static ExampleData create() {
            return new ExampleData();
        }

        static ExampleData load(CompoundTag tag, HolderLookup.Provider registries) {
            ExampleData data = create();
            data.flag = tag.getBoolean("flag");
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putBoolean("flag", flag);
            return tag;
        }
    }

    @Test
    void roundTripsThroughNbt() {
        ExampleData original = ExampleData.create();
        original.flag = true;

        CompoundTag tag = original.save(new CompoundTag(), null);
        ExampleData loaded = ExampleData.load(tag, null);

        assertTrue(loaded.flag);
    }
}
