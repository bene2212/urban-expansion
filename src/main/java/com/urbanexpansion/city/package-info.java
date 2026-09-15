/**
 * Stadtmodul (ab Phase 1).
 *
 * <p>Verwaltet die Stadt als zentrale Spieleinheit: Rathaus, Stadtname, Startgebiet und die
 * Verknüpfung zur Stadtkasse (siehe {@code economy}-Modul). Der kurzlebige {@link
 * com.urbanexpansion.city.CityContext} stellt für serverseitige Oberflächen und Aktionen die
 * geprüfte Zuordnung zur MineColonies-Kolonie bereit. Grundstücke und Land Value werden im {@code
 * land}-Modul verwaltet, nicht hier.</p>
 */
package com.urbanexpansion.city;
