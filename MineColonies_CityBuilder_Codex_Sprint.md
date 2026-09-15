# MineColonies City-Builder Expansion — Codex Development Sprint

> **Ziel dieses Dokuments:** Dieses Dokument dient als Arbeitsplan für einen längeren Codex-Entwicklungssprint. Die Aufgaben sollen **in Reihenfolge** bearbeitet werden. Codex soll nicht nur Vorschläge machen, sondern den bestehenden Code untersuchen, Änderungen implementieren, kompilieren/testen und auftretende Fehler beheben.

## 0. Projektvision

Dieses Projekt ist **keine Neuimplementierung von MineColonies**. MineColonies bleibt die Grundlage für Kolonien, Kolonisten, Berufe/Arbeiter, Gebäude und Gebäudelevel, Wohnplätze, Work Orders/Bauaufträge, Builder/Baufortschritt, vorhandene Bedürfnisse und Mechaniken sowie bestehende Colony-/Citizen-/Building-Daten.

Die Erweiterung soll MineColonies in Richtung eines umfangreicheren **Städtebau- und Management-Simulators innerhalb von Minecraft** entwickeln. Neue Systeme bauen darauf auf: Stadtplanung, Grundstücke, Karten- und Verwaltungsansichten, 2D-/3D-Stadtansicht, Zonen, Stadtstatistiken, zusätzliche Managementinformationen, Verwaltungsprogression, Digitalisierung, späterer Tablet-Zugriff sowie Wirtschaft und Infrastruktur.

**MineColonies ist die Source of Truth für alles, was MineColonies bereits verwaltet.**

# 1. Globale Regeln für ALLE Aufgaben

## 1.1 Erst analysieren, dann implementieren
Vor jeder Änderung relevante Klassen/Packages/Systeme suchen, bestehende Teilimplementierungen prüfen, verfügbare MineColonies-APIs und Daten prüfen, bestehende Architektur weiterverwenden und erst danach implementieren. Keine zweite Implementierung erstellen, nur weil die vorhandene Architektur nicht sofort offensichtlich ist.

## 1.2 MineColonies nicht duplizieren
Vor neuen Systemen ausdrücklich prüfen, ob MineColonies Funktion oder Daten bereits bereitstellt. Falls ja: MineColonies-Daten/API nutzen und nur zusätzliche Funktionalität dieses Mods ergänzen. Insbesondere keine parallelen Systeme für Citizens, Buildings, Jobs, Residences, Work Orders, Colony Membership, Builder Progress oder vorhandene MineColonies-Ressourcen erstellen.

## 1.3 Bestehenden Projektcode respektieren
Keine funktionierenden Systeme unnötig neu schreiben. Naming Conventions und Packages weiterverwenden, wiederverwendbare Komponenten bevorzugen, God Classes vermeiden, UI/Datenmodell/Netzwerklogik trennen und dynamisch verfügbare Daten nicht hardcoden.

## 1.4 Client/Server sauber behandeln
Für jede Funktion prüfen, welche Daten serverseitig autoritativ sind, was der Client nur anzeigen darf, welche Aktionen serverseitig validiert werden und was synchronisiert werden muss. Grundstückskäufe, Besitzänderungen, Berechtigungen und Wirtschaftsdaten immer serverseitig validieren.

## 1.5 Persistenz
Neue persistente Gameplay-Daten müssen gespeichert, nach Weltneustart geladen und migrationsfreundlich strukturiert werden. Keine autoritativen Daten ausschließlich in Screens oder Client-Caches halten.

## 1.6 Nach jeder Aufgabe
Projekt kompilieren, Compilerfehler beheben, relevante Tests ausführen, Null-/Edge-Cases prüfen, Imports/ungenutzten Code aufräumen, geänderte Dateien kurz dokumentieren und offene Probleme nennen. Nicht mit kaputtem Build zur nächsten Aufgabe wechseln.

# PHASE A — BESTANDSAUFNAHME UND ARCHITEKTUR

## Aufgabe 1 — Vollständige Projektanalyse
Analysiere das gesamte Mod-Projekt: Mod Loader/Minecraft-Version, MineColonies-Version, Integrationen, Town-Hall-Klassen, GUI, Netzwerk/Packets, Persistenz, Grundstückssystem, Kartenimplementierung, 2D/3D-Ansätze, Rendering, Permissions, TODOs und technische Schulden. Erstelle/aktualisiere `docs/ARCHITECTURE.md`. Noch keine große Neuimplementierung.

## Aufgabe 2 — MineColonies Integration Audit
Prüfe Colony, Citizen, Building, Building Level, Work Orders, Jobs, Residences, Builder, Colony Permissions und Colony Ownership. Klassifiziere bestehende Funktionen als korrekt integriert, auf MineColonies umzustellen oder wirklich mod-eigen. Kleine sichere Verbesserungen direkt durchführen.

## Aufgabe 3 — Gemeinsame City-Daten-Schicht
Prüfe verstreute direkte MineColonies-Abfragen in UIs. Falls nötig, schlanke Adapter-/Service-Schicht einführen. Keine Kopie der Colony-Daten. Town-Hall-Buch, Computer und später Tablet sollen dieselben Datenquellen verwenden.

# PHASE B — GRUNDSTÜCKSSYSTEM

## Aufgabe 4 — Bestehendes Grundstückssystem auditieren
Datenmodell, Besitz, Colony-Zuordnung, Chunk-Koordinaten, Kaufstatus, Preis, Persistenz, Netzwerk-Sync und GUI-Anbindung analysieren. Bestehendes verbessern statt parallel neu bauen.

## Aufgabe 5 — Grundstückskauf robust fertigstellen
Serverseitig Rechte, Chunk, Verfügbarkeit, Kaufregeln, ggf. Bezahlung und Doppelkauf/Race Conditions validieren. Danach speichern, synchronisieren und UI aktualisieren.

## Aufgabe 6 — Grundstücksverkauf
Sauberen Verkauf/Rückgabe-Mechanismus mit Berechtigungen, Gebäuden/MineColonies-Strukturen, Abhängigkeiten und UI-Sicherheitsabfrage implementieren. Keine MineColonies-Gebäude ungewollt zerstören.

## Aufgabe 7 — Grundstücks-Metadaten
Mod-eigene Metadaten wie Anzeigename, Nutzungstyp, Kaufzeit, optional Status/Tags migrationsfreundlich ergänzen, ohne MineColonies-Daten zu duplizieren.

## Aufgabe 8 — Grundstückskategorien / Zonen-Grundlage
Zonen wie Unassigned, Residential, Commercial, Industrial, Civic, Infrastructure und Special als persistentes, über UI änderbares und auf der Karte renderbares Grundsystem implementieren. Noch keine übergroße Simulation daran hängen.

# PHASE C — TOWN-HALL-BUCH UND 2D-KARTE

## Aufgabe 9 — Town-Hall-GUI Architektur prüfen
Bestehendes Buch-GUI analysieren, Screens nicht unnötig neu bauen, gemeinsame Komponenten erkennen, Rendering von Gameplay-Logik trennen und Minecraft-taugliche Skalierung sicherstellen. Bestehenden Buchstil behalten.

## Aufgabe 10 — Grundstücksseite vollständig verbinden
Links programmatisch gerenderte Stadt-/Chunkkarte, rechts Details des ausgewählten Grundstücks: Koordinaten, Status, Colony/Besitz, Zoning, Preis, relevante MineColonies-Gebäude und mögliche Aktionen, soweit tatsächlich verfügbar.

## Aufgabe 11 — Karten-Selektion
Hover, visuelles Highlight, Klickauswahl, persistente Auswahlmarkierung, Aktualisierung der rechten Detailseite und sinnvolle Tooltips implementieren.

## Aufgabe 12 — Karten-Navigation
Drag/Pan, Zoom mit Grenzen, Reset/Center, Zentrierung auf Colony/Town Hall und optional ausgewähltes Objekt stabil implementieren.

## Aufgabe 13 — Karten-Layer-System
Erweiterbares, einzeln schaltbares Layer-System für Grundstücke, Zonen, MineColonies-Gebäude, ggf. Straßen, performant sinnvolle Citizens und Work Orders/Baustellen.

## Aufgabe 14 — Gebäude auf 2D-Karte
MineColonies-Gebäude anhand realer Daten mit Typ, Position, Level und Bau-/Upgrade-Status anzeigen. Klick für spätere Detailansicht vorbereiten.

# PHASE D — 3D-STADTANSICHT

## Aufgabe 15 — Bestehende 3D-Implementierung analysieren
Vorhandenen 3D-Code vollständig untersuchen und weiterverwenden; kein zweites Rendering-System daneben bauen.

## Aufgabe 16 — 2D / 3D / Vollbild-Steuerung
Buttons `2D`, `3D`, `Fullscreen` vollständig funktional machen. Auswahl und relevante Kartenposition beim Wechsel möglichst erhalten.

## Aufgabe 17 — Dynamische 3D-Kamera
Colony Bounds und Mittelpunkt bestimmen; Kameraentfernung/FOV automatisch an Stadtgröße anpassen. Kleine Kolonien näher, große weiter entfernt. Keine nur für eine Stadtgröße passenden Konstanten.

## Aufgabe 18 — 3D-Kamerasteuerung
Rotation, Zoom, sinnvollen Pan/Fokus, Reset und Focus Selected intuitiv implementieren.

## Aufgabe 19 — 3D-Selektion
Grundstücke/relevante Objekte in 3D auswählbar machen und dieselbe Detail-Datenlogik wie 2D verwenden.

## Aufgabe 20 — 3D-Performance
Block-/Chunk-Abfragen pro Frame, wiederholte MineColonies-Abfragen, Caching, Render Distance und große Colonies profilieren und gezielt optimieren.

# PHASE E — MINECOLONIES MANAGEMENT-INTEGRATION

## Aufgabe 21 — Citizen-Übersicht
Keine eigene Citizen-Datenbank. MineColonies-Daten für Name, Beruf, Arbeitsplatz, Wohnort, verfügbare Skills/Level und Status anzeigen. Suche/Filter ergänzen.

## Aufgabe 22 — Citizen-Detailansicht
Zusätzliche tatsächlich verfügbare MineColonies-Daten anzeigen. Bestehende MineColonies-Aktionen nicht unnötig duplizieren; UI primär als zusätzliche Verwaltungsansicht behandeln.

## Aufgabe 23 — Gebäudeübersicht
MineColonies-Gebäude zentral mit Typ, Level, Position, Arbeitern, ggf. Bewohnern, Upgrade-/Bauzustand und Work Order anzeigen; Filter nach Typ/Status.

## Aufgabe 24 — Gebäude-Detailansicht
Liste, 2D-Karte und 3D-Karte mit derselben Gebäude-Detaildatenquelle verbinden.

## Aufgabe 25 — Work Orders / Baustellen
MineColonies Work Orders mit aktiven Bauprojekten, Upgrades, Builder, verfügbarem Status/Fortschritt und Standort integrieren und optional auf Karte markieren.

# PHASE F — CITY DASHBOARD

## Aufgabe 26 — Stadtübersicht
Town-Hall-Dashboard als Zusammenfassung bestehender MineColonies- und eigener Daten: Einwohner, freie Wohnplätze, Beschäftigte, Gebäude, Bauprojekte, erworbene Grundstücke, Stadtfläche, Zonenverteilung. Nur belastbare Daten anzeigen.

## Aufgabe 27 — Warnungs-/Hinweissystem
Verwaltungsprobleme wie fehlende Wohnplätze, unbesetzte Arbeitsplätze, Bauprojekte, Grundstücksprobleme, fehlende Rechte und Sync-Fehler sauber darstellen. Gameplay-Hinweise von technischen Fehlern unterscheiden.

## Aufgabe 28 — Benachrichtigungsarchitektur
Schlanke mod-eigene Notifications ergänzend zu MineColonies: Grundstück gekauft, Zone geändert, Verwaltungsfunktion freigeschaltet, Digitalisierung verfügbar.

# PHASE G — PROGRESSION UND DIGITALISIERUNG

## Aufgabe 29 — Verwaltungs-Progression
Zentrale Progressionslogik für eigene Features anhand Town-Hall-Level/Colony-Fortschritt. MineColonies-Level verwenden, keine zweite Level-Logik. Unlocks möglichst datengetrieben.

## Aufgabe 30 — Digitalisierung vorbereiten
Übergang frühes Spiel = Verwaltungsbuch, späteres Spiel = Computer technisch vorbereiten. Ab zentral konfigurierbarer Schwelle Meldung wie „Die Digitalisierung der Stadtverwaltung schreitet voran.“ ermöglichen.

## Aufgabe 31 — Gemeinsames View-Model für Buch und Computer
Gemeinsame Daten-/Action-Schnittstellen für Buch, Computer und später Tablet schaffen. UI-Layouts dürfen unterschiedlich sein, Backend-Systeme nicht.

## Aufgabe 32 — Computer-GUI Grundgerüst
Modernes Town-Hall-Computer-Grundgerüst für Navigation, Dashboard, Map, Citizens, Buildings, Plots und Notifications vorbereiten. Buch weiterhin funktionsfähig halten.

# PHASE H — TABLET-VORBEREITUNG

## Aufgabe 33 — Remote-Access Architektur
Grundlage für später craftbares Tablet schaffen: gemeinsame Datenquelle, serverseitige Rechte, eindeutiger Colony-Kontext und Multiplayer-Unterstützung.

## Aufgabe 34 — Tablet-Berechtigungen
Wiederverwendbare Rechte für Verwaltung öffnen, Grundstück kaufen/verkaufen, Zone ändern und Read-only definieren. MineColonies-Permissions bevorzugen bzw. sinnvoll erweitern.

# PHASE I — UX UND POLISHING

## Aufgabe 35 — Gemeinsame UI-Komponenten
Wiederkehrende Buttons, Tabs, Tooltips, Scroll Lists, Search Fields, Confirm Dialogs, Error Messages, Loading und Empty States nur bei echter Wiederverwendung extrahieren.

## Aufgabe 36 — Tooltips und Feedback
Nicht offensichtliche Interaktionen erklären und Feedback für Erfolg, ungültige Aktion, fehlende Rechte, Kauf, Verkauf und Zonenänderung im Minecraft-Stil ergänzen.

## Aufgabe 37 — Empty/Error States
Saubere Zustände für keine Grundstücke, keine Work Orders, keine Auswahl, Colony nicht verfügbar, noch nicht synchronisierte Daten und fehlende Permissions.

## Aufgabe 38 — Sound Feedback
Geeignete bestehende Minecraft-Sounds subtil für Button, Kauf, Fehler und Bestätigung verwenden.

# PHASE J — MULTIPLAYER, ROBUSTHEIT UND PERFORMANCE

## Aufgabe 39 — Multiplayer Audit
Gleichzeitig geöffnete Menüs, parallelen Grundstückskauf, Permission-Änderungen, Colony-Wechsel, Disconnect und Datenaktualisierung prüfen. Server bleibt autoritativ.

## Aufgabe 40 — Netzwerk Audit
Eigene Packets auf minimale Daten, Validierung, Client-Manipulationsschutz, unnötige Full-State-Syncs und Fehlerbehandlung prüfen.

## Aufgabe 41 — Persistenz Audit
Welt speichern/neu laden und Grundstücke, Zonen, Metadaten, Progression, ggf. Notifications und Konfiguration prüfen. Bestehende Welten möglichst kompatibel halten.

## Aufgabe 42 — Große Colony testen
Viele Citizens, Buildings, Plots und Work Orders berücksichtigen. UI/Kartenrendering profilieren. Keine teuren Full Scans pro Render-Frame.

# PHASE K — CODE QUALITY

## Aufgabe 43 — Null Safety und Defensive Integration
Temporär fehlende MineColonies-Daten bei Weltwechsel, Login, Chunk Loading, Screen Opening und Server Sync defensiv behandeln, ohne Exceptions einfach zu verschlucken.

## Aufgabe 44 — Logging
Logging vereinheitlichen: diagnostisch hilfreich, aber kein Konsolen-Spam.

## Aufgabe 45 — Konfiguration
Sinnvolle nicht-hardcoded Werte identifizieren: Digitalisierungs-Level, Zoomgrenzen, Unlocks, Grundstücksregeln, Performance-Limits. Nicht überkonfigurieren.

## Aufgabe 46 — Refactoring
Erst jetzt größere Refactorings: Duplikate entfernen, Verantwortlichkeiten klären, große Klassen sinnvoll aufteilen und gemeinsame APIs konsolidieren. Kein Refactoring um seiner selbst willen.

# PHASE L — ABSCHLUSSPRÜFUNG

## Aufgabe 47 — Gesamter Build
Vollständigen Build ausführen und Compile Errors, relevante Warnings, Imports und Ressourcenfehler beheben.

## Aufgabe 48 — Gameplay Flow prüfen
Zusammenhängend testen: Colony/Town Hall → Verwaltungs-GUI → Dashboard → Karte → Grundstück auswählen → Details → kaufen → Zone zuweisen → Gebäude auf Karte → Gebäude auswählen → Bürgerdaten → Work Orders → 2D/3D → Fullscreen → speichern → Welt neu laden → Daten erneut prüfen. Fehler direkt beheben.

## Aufgabe 49 — Regression Check
Sicherstellen, dass Town Hall, Buildings, Citizens, Builder, Work Orders, Permissions und Colony Loading von MineColonies nicht beschädigt wurden. Mod muss additiv bleiben.

## Aufgabe 50 — Entwicklungsdokumentation aktualisieren
`docs/ARCHITECTURE.md` aktualisieren und `docs/ROADMAP.md` mit Implemented, Partially Implemented, Planned, Technical Debt und Bugs/Known Issues pflegen. Fertige Features nicht als TODO aufführen.

# BONUS-PHASE — NUR WENN DER SPRINT SCHNELLER ALS ERWARTET LÄUFT

## Bonus 1 — Stadtwirtschaft konzeptionell vorbereiten
Vorhandene MineColonies-/kompatible Economy prüfen und Stadthaushalt, Einnahmen, Ausgaben, Grundstückskosten und spätere Steuern konzipieren. Keine redundante Economy bauen.

## Bonus 2 — Infrastruktur-Layer
Architektur/Integrationspunkte für Straßen, Versorgung, öffentliche Einrichtungen und Verkehrs-/Erreichbarkeitsdaten vorbereiten.

## Bonus 3 — City Events
Erweiterbares Ereignissystem für spätere Stadtfeste, Besucher, Krisen, wirtschaftliche Ereignisse und Infrastrukturprobleme konzipieren, ohne MineColonies-Raids/Events zu kollidieren.

## Bonus 4 — Stadtentwicklung / Milestones
City-Builder-Meilensteine über Einwohnerzahl, Stadtfläche, Town-Hall-Level oder Gebäudebestand konzipieren und mit späteren Feature-Unlocks verbinden.

## Bonus 5 — zukünftige Systeme dokumentieren
In `docs/ROADMAP.md` Integrationsideen für Stadtwirtschaft, Steuern, Unternehmen/Gewerbe, Infrastruktur, Verkehr, öffentliche Dienste, Sicherheit/Polizei, Gefängnis, Tourismus, Stadtgesetze, Zufriedenheit, Versorgung und Statistiken dokumentieren. Nicht blind vollständig implementieren.

# Abschlussauftrag an Codex

Wenn alle Aufgaben abgeschlossen oder soweit möglich bearbeitet wurden:
1. Vollständigen Build ausführen.
2. Alle durch Änderungen entstandenen Buildfehler beheben.
3. MineColonies-Integration auf Duplikation prüfen.
4. Neue TODO/FIXME prüfen.
5. Client/Server-Sicherheit prüfen.
6. Persistenz prüfen.
7. Kartenperformance prüfen.
8. `docs/ARCHITECTURE.md` aktualisieren.
9. `docs/ROADMAP.md` aktualisieren.
10. `docs/SPRINT_REPORT.md` erstellen.

`SPRINT_REPORT.md` enthält implementierte Features, geänderte Kernsysteme, neue Klassen/Systeme, verwendete MineColonies-APIs, bekannte Probleme, offene Aufgaben, Performance-/Multiplayer-Risiken und die empfohlenen nächsten fünf Entwicklungsschritte.

# Definition of Done

Eine Aufgabe ist erst erledigt, wenn vorhandener Code analysiert, MineColonies nicht unnötig dupliziert, die Funktion implementiert, Client/Server-Verantwortung korrekt, Persistenz korrekt, Build erfolgreich, Edge Cases berücksichtigt und bestehende Funktionen nicht offensichtlich beschädigt wurden.

# Wichtigste Leitlinie

> **Build on MineColonies, don't rebuild MineColonies.**

MineColonies stellt die Simulation von Kolonie, Bürgern und Gebäuden bereit. Dieses Projekt setzt darauf die nächste Ebene:

**Stadtplanung + Verwaltung + Grundstücke + Karten + Management + Progression + moderne City-Builder-Systeme.**
