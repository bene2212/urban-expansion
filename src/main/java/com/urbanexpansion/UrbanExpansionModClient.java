package com.urbanexpansion;

import com.urbanexpansion.ui.CustomTownHallTabInjector;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client-seitiger Einstiegspunkt. Wird auf dedizierten Servern nicht geladen.
 *
 * <p>Jeder Listener, der client-only Klassen referenziert (z. B. {@link CustomTownHallTabInjector},
 * das {@code Screen}/BlockUI-Klassen anfasst), muss von HIER aus registriert werden, nie vom
 * gemeinsamen {@link UrbanExpansionMod} aus — siehe {@code com.urbanexpansion.network.NetworkHandler}
 * für die Dist-Falle, die das umgeht.</p>
 */
@Mod(value = UrbanExpansionMod.MODID, dist = Dist.CLIENT)
public class UrbanExpansionModClient {

    public UrbanExpansionModClient(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        NeoForge.EVENT_BUS.addListener(CustomTownHallTabInjector::onScreenInit);
        NeoForge.EVENT_BUS.addListener(CustomTownHallTabInjector::onScreenOpening);
    }
}
