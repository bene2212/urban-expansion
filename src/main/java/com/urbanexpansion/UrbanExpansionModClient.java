package com.urbanexpansion;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/**
 * Client-seitiger Einstiegspunkt. Wird auf dedizierten Servern nicht geladen.
 */
@Mod(value = UrbanExpansionMod.MODID, dist = Dist.CLIENT)
public class UrbanExpansionModClient {

    public UrbanExpansionModClient(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }
}
