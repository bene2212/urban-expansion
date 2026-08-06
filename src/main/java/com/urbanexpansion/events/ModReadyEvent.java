package com.urbanexpansion.events;

/**
 * Wird einmalig gepostet, nachdem Urban Expansion seine modübergreifende Infrastruktur
 * (Konfiguration, Event-Bus-Registrierung) initialisiert hat. Dient als Referenzbeispiel für das
 * Event-System und als Erweiterungspunkt für Module, die auf den Systemstart reagieren müssen.
 */
public final class ModReadyEvent extends UrbanExpansionEvent {
}
