package com.urbanexpansion.events;

import net.neoforged.bus.api.Event;

/**
 * Basisklasse für alle eigenen Events von Urban Expansion.
 *
 * <p>Fachmodule sollen laut Architekturvorgabe möglichst keine gegenseitigen Abhängigkeiten haben.
 * Statt sich direkt zu referenzieren, kommunizieren sie über Events, die auf
 * {@link net.neoforged.neoforge.common.NeoForge#EVENT_BUS} gepostet werden. Beispiel: Das
 * Grundstücksmodul postet ein "Grundstück gekauft"-Event, auf das das Wirtschaftsmodul reagiert,
 * ohne dass beide Module voneinander wissen müssen.</p>
 */
public abstract class UrbanExpansionEvent extends Event {
}
